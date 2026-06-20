package com.quanxiaoha.airobot.enums;


import com.quanxiaoha.airobot.exception.BaseExceptionInterface;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author: 犬小哈
 * @url: www.quanxiaoha.com
 * @date: 2023-08-15 10:33
 * @description: 响应异常码
 **/
@Getter
@AllArgsConstructor
public enum ResponseCodeEnum implements BaseExceptionInterface {

    SYSTEM_ERROR("10000","出错了,后台小哥正在努力修复中..."),
    PARAM_NOT_VALID("10001","参数错误"),
    // ----------- 业务异常状态码 -----------
    CHAT_NOT_EXISTED("20000", "此对话不存在"),
    UPLOAD_FILE_CANT_EMPTY("20001", "上传文件不能为空"),
    ONLY_SUPPORT_FILE("20002", "仅支持 .md/.txt/.pdf 格式文件"),
    UPLOAD_FILE_FAILED("20003", "文件上传失败"),
    FILE_NOT_FOUND("20004","问答文件不存在"),
    FILE_CANT_DELETE("20005","正在处理问答文件,不允许删除")
    ;


    private String errorCode;

    private String errorMessage;
}
