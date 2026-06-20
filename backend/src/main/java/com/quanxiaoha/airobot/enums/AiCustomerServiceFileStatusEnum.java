package com.quanxiaoha.airobot.enums;


import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum AiCustomerServiceFileStatusEnum {


    PENDING(0, "待处理"),
    VECTORIZING(1, "向量化中"),
    COMPLETED(2, "已完成"),
    FAILED(3, "失败"),
    ;

    private Integer code;
    private String description;

    /**
     * 根据 code 获取枚举
     *
     * @param code
     * @return
     */
    public static AiCustomerServiceFileStatusEnum codeOf(Integer code) {
        if (code == null) {
            return null;
        }
        for (AiCustomerServiceFileStatusEnum status : values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        return null;
    }
}
