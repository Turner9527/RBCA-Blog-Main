package com.example.demo.common;

import lombok.Data;

import java.io.Serializable;

/**
 * 统一结果返回类
 * 适用于所有 Controller 接口的返回
 */
@Data
public class Result implements Serializable {

    private static final long serialVersionUID = 1L;

    // 状态码
    private int code;

    // 提示信息
    private String msg;

    // 返回的数据
    private Object data;

    // ==================== 成功响应 ====================

    /**
     * 返回成功结果（带数据）
     */
    public static Result success(Object data) {
        return success(200, "操作成功", data);
    }

    /**
     * 返回成功结果（无数据）
     */
    public static Result success() {
        return success(200, "操作成功", null);
    }

    /**
     * 自定义成功结果
     */
    public static Result success(int code, String msg, Object data) {
        Result r = new Result();
        r.setCode(code);
        r.setMsg(msg);
        r.setData(data);
        return r;
    }

    // ==================== 失败响应 ====================

    /**
     * 返回失败结果
     */
    public static Result error() {
        return error(400, "操作失败", null);
    }

    /**
     * 返回失败结果（自定义消息）
     */
    public static Result error(String msg) {
        return error(400, msg, null);
    }

    /**
     * 自定义失败结果
     */
    public static Result error(int code, String msg, Object data) {
        Result r = new Result();
        r.setCode(code);
        r.setMsg(msg);
        r.setData(data);
        return r;
    }
}