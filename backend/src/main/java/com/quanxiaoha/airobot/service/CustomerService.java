package com.quanxiaoha.airobot.service;


import com.quanxiaoha.airobot.model.vo.customerService.DeleteFileReqVO;
import com.quanxiaoha.airobot.model.vo.customerService.FindFilePageListReqVO;
import com.quanxiaoha.airobot.model.vo.customerService.FindFilePageListRspVO;
import com.quanxiaoha.airobot.model.vo.customerService.UpdateFileReqVO;
import com.quanxiaoha.airobot.utils.PageResponse;
import com.quanxiaoha.airobot.utils.Response;
import org.springframework.web.multipart.MultipartFile;

/**
 * AI客服
 */
public interface CustomerService {

    /**
     * 上传问答文件,支持md/txt/pdf
     * @param file
     * @return
     */
    Response<?>uploadFile(MultipartFile file);

    /**
     * 删除问答文件
     * @param deleteFileReqVO
     * @return
     */
    Response<?>deleteFile(DeleteFileReqVO deleteFileReqVO);

    /**
     * 分页查询 Markdown 问答文件
     * @param findFilePageListReqVO
     * @return
     */
    PageResponse<FindFilePageListRspVO> findFilePageList(FindFilePageListReqVO findFilePageListReqVO);

    /**
     * 修改问答文件信息
     * @param updateFileReqVO
     * @return
     */
    Response<?> updateFile(UpdateFileReqVO updateFileReqVO);
}
