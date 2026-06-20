package com.quanxiaoha.airobot.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.unit.DataSizeUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.quanxiaoha.airobot.domain.dos.AiCustomerServiceFileStorageDO;
import com.quanxiaoha.airobot.domain.mapper.AiCustomerServiceFileStorageMapper;
import com.quanxiaoha.airobot.enums.AiCustomerServiceFileStatusEnum;

import com.quanxiaoha.airobot.enums.ResponseCodeEnum;
import com.quanxiaoha.airobot.event.AiCustomerServiceFileUploadedEvent;
import com.quanxiaoha.airobot.exception.BizException;
import com.quanxiaoha.airobot.model.vo.customerService.DeleteFileReqVO;
import com.quanxiaoha.airobot.model.vo.customerService.FindFilePageListReqVO;
import com.quanxiaoha.airobot.model.vo.customerService.FindFilePageListRspVO;
import com.quanxiaoha.airobot.model.vo.customerService.UpdateFileReqVO;
import com.quanxiaoha.airobot.service.CustomerService;
import com.quanxiaoha.airobot.utils.PageResponse;
import com.quanxiaoha.airobot.utils.Response;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class CustomerServiceImpl implements CustomerService {

    @Value("${customer-service.storage-path}")
    private String storagePath;
    @Resource
    private VectorStore vectorStore;
    @Resource
    private AiCustomerServiceFileStorageMapper  aiCustomerServiceFileStorageMapper;
    @Resource
    private ApplicationEventPublisher eventPublisher;//注入事件发布器

    /**
     * 上传文件
     * @param file
     * @return
     */
    @Override
    public Response<?> uploadFile(MultipartFile file){
        //校验文件不能为空
        if (file==null|| file.isEmpty()){
            throw new BizException(ResponseCodeEnum.UPLOAD_FILE_CANT_EMPTY);
        }

        //获取原始文件名(取出空格)
        String originalFilename= StringUtils.trimToEmpty(file.getOriginalFilename());

        //验证文件类型,支持Markdown,txt,pdf
        if(StringUtils.isBlank(originalFilename)||!isSupportFile(originalFilename)){
            throw new BizException(ResponseCodeEnum.ONLY_SUPPORT_FILE);
        }

        try{
            //重新生成文件名(防止文件名冲突导致覆盖)
            String newFilename= UUID.randomUUID().toString()+"-"+originalFilename;

            //构建存储路径
            Path storageDirectory= Paths.get(storagePath);
            Path targetPath=storageDirectory.resolve(newFilename);

            //确保目录存在
            Files.createDirectories(storageDirectory);

            //保存文件
            file.transferTo(targetPath.toFile());

            // 记录操作日志
            log.info("## 问答文件存储成功, 文件名：{} -> 存储路径：{}", originalFilename, targetPath);

            // 1、入库文件DO
            AiCustomerServiceFileStorageDO fileDO = AiCustomerServiceFileStorageDO.builder()
                    .originalFileName(originalFilename)
                    .newFileName(newFilename)
                    .filePath(targetPath.toString())
                    .fileSize(file.getSize())
                    .status(AiCustomerServiceFileStatusEnum.PENDING.getCode())
                    .createTime(LocalDateTime.now())
                    .updateTime(LocalDateTime.now())
                    .build();
            aiCustomerServiceFileStorageMapper.insert(fileDO);

            // 获取自增主键ID
            Long id = fileDO.getId();

            // 组装元数据
            Map<String, Object> metadatas = new HashMap<>();
            metadatas.put("fileStorageId", id);
            metadatas.put("originalFileName", originalFilename);

            // 发布事件（替换为新事件类，多传originalFileName）
            eventPublisher.publishEvent(AiCustomerServiceFileUploadedEvent.builder()
                    .id(id)
                    .filePath(targetPath.toString())
                    .originalFileName(originalFilename) // 新增：传给监听器用于判断后缀
                    .metadatas(metadatas)
                    .build());

            return Response.success();
        }catch (IOException e){
            log.error("## 问答文件上传失败,文件名:{}",originalFilename,e);
            throw new BizException(ResponseCodeEnum.UPLOAD_FILE_FAILED);
        }
    }


    /**
     * 删除问答文件
     * @param deleteFileReqVO
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Response<?> deleteFile(DeleteFileReqVO deleteFileReqVO) {
        Long id=deleteFileReqVO.getId();

        //查询该文件记录
        AiCustomerServiceFileStorageDO aiCustomerServiceFileStorageDO=aiCustomerServiceFileStorageMapper.selectById(id);

        //若记录不存在
        if (Objects.isNull(aiCustomerServiceFileStorageDO)){
            throw new BizException(ResponseCodeEnum.FILE_NOT_FOUND);
        }

        //正在处理中的文件,无法删除
        AiCustomerServiceFileStatusEnum statusEnum=AiCustomerServiceFileStatusEnum.codeOf(aiCustomerServiceFileStorageDO.getStatus());
        if(Objects.equals(statusEnum,AiCustomerServiceFileStatusEnum.PENDING)
        ||Objects.equals(statusEnum,AiCustomerServiceFileStatusEnum.VECTORIZING)){
            throw new BizException(ResponseCodeEnum.FILE_CANT_DELETE);
        }

        //删除文件表记录
        aiCustomerServiceFileStorageMapper.deleteById(id);

        //删除向量化数据
        vectorStore.delete(String.format("StorageId == %s",id));

        //删除本地文件
        String filePath= aiCustomerServiceFileStorageDO.getFilePath();
        try {
            FileUtils.forceDelete(new File(filePath));
        } catch (IOException e) {
            log.error("##  问答文件删除失败：", e);
        }
        return Response.success();
    }

    /**
     * 分页查询问答文件
     * @param findFilePageListReqVO
     * @return
     */
    @Override
    public PageResponse<FindFilePageListRspVO> findFilePageList(FindFilePageListReqVO findFilePageListReqVO) {
        // 获取当前页、以及每页需要展示的数据数量
        Long current = findFilePageListReqVO.getCurrent();
        Long size = findFilePageListReqVO.getSize();

        String fileName = findFilePageListReqVO.getFileName();
        // 起始结束日期
        LocalDate startDate = findFilePageListReqVO.getStartDate();
        LocalDate endDate = findFilePageListReqVO.getEndDate();

        // 结束日期加一天，确保结束日期包含当天数据
        if (Objects.nonNull(endDate)) {
            endDate = endDate.plusDays(1);
        }

        // 执行分页查询
        Page<AiCustomerServiceFileStorageDO> storageDOPage = aiCustomerServiceFileStorageMapper
                .selectPageList(current, size, fileName, startDate, endDate);

        List<AiCustomerServiceFileStorageDO> storageDOS=storageDOPage.getRecords();

        List<FindFilePageListRspVO> vos=null;
        if(CollUtil.isNotEmpty(storageDOS)){
            vos=storageDOS.stream()
                    .map(storageDO->FindFilePageListRspVO.builder()
                            .id(storageDO.getId())
                            .originalFileName(storageDO.getOriginalFileName())
                            .fileSize(DataSizeUtil.format(storageDO.getFileSize()))
                            .status(storageDO.getStatus())
                            .createTime(storageDO.getCreateTime())
                            .updateTime(storageDO.getUpdateTime())
                            .remark(storageDO.getRemark())
                            .build())
                    .collect(Collectors.toList());
        }

        return PageResponse.success(storageDOPage,vos);
    }

    /**
     * 修改问答文件信息
     * @param updateFileReqVO
     * @return
     */
    @Override
    public Response<?> updateFile(UpdateFileReqVO updateFileReqVO) {
        //文件ID
        Long id= updateFileReqVO.getId();
        String remark= updateFileReqVO.getRemark();

        int count=aiCustomerServiceFileStorageMapper.updateById(AiCustomerServiceFileStorageDO.builder()
                        .id(id)
                        .remark(remark)
                        .updateTime(LocalDateTime.now())
                .build());

        if(count==0){
            throw new BizException(ResponseCodeEnum.FILE_NOT_FOUND);
        }

        return Response.success();
    }

    /**
     * 验证文件是否为支持格式:md/txt/pdf
     * @param filename
     * @return
     */
    private boolean isSupportFile(String filename){
        if(StringUtils.isBlank(filename)){
            return false;
        }
        String extension= FilenameUtils.getExtension(filename);
        String ext=StringUtils.lowerCase(extension);
        return "md".equals(ext)||"txt".equals(ext)||"pdf".equals(ext);
    }

}
