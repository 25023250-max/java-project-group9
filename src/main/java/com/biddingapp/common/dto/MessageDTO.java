package com.biddingapp.common.dto;

import java.io.Serializable;

public class MessageDTO implements Serializable {
    private static final long serialVersionUID = 1L; // Đảm bảo phiên bản class khớp nhau

    private String action; // Hành động: "LOGIN", "BID", "LOGOUT"
    private Object data;   // Dữ liệu mang theo (VD: chuỗi username, hoặc đối tượng Bid)

    public MessageDTO(String action, Object data) {
        this.action = action;
        this.data = data;
    }

    public String getAction() { return action; }
    public Object getData() { return data; }
}