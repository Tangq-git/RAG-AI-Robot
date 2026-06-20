package com.quanxiaoha.airobot.domain.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.quanxiaoha.airobot.domain.dos.AiCustomerServiceFileStorageDO;
import org.apache.commons.lang3.StringUtils;

import java.time.LocalDate;
import java.util.Objects;

/**
 * @Author: 犬小哈
 * @Date: 2025/8/11 11:36
 * @Version: v1.0.0
 * @Description: TODO
 **/
public interface AiCustomerServiceFileStorageMapper extends BaseMapper<AiCustomerServiceFileStorageDO> {


    /**
     * 分页查询
     * @param current
     * @param size
     * @return
     */
    default Page<AiCustomerServiceFileStorageDO> selectPageList(Long current,Long size, String fileName, LocalDate startDate, LocalDate endDate){
        //分页对象(查询第几页,每页多少数据)
        Page<AiCustomerServiceFileStorageDO>page=new Page<>(current,size);

        // 构建查询条件
        LambdaQueryWrapper<AiCustomerServiceFileStorageDO> wrapper = Wrappers.<AiCustomerServiceFileStorageDO>lambdaQuery()
                .like(StringUtils.isNotBlank(fileName), AiCustomerServiceFileStorageDO::getOriginalFileName, fileName) // like 模块查询
                .ge(Objects.nonNull(startDate), AiCustomerServiceFileStorageDO::getCreateTime, startDate) // 大于等于 startDate
                .le(Objects.nonNull(endDate), AiCustomerServiceFileStorageDO::getCreateTime, endDate)  // 小于等于 endDate
                .orderByDesc(AiCustomerServiceFileStorageDO::getCreateTime); // 按创建时间倒叙
        return selectPage(page,wrapper);
    }
}