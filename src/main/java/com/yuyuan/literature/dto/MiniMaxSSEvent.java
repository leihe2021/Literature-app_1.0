package com.yuyuan.literature.dto;

import lombok.Data;

@Data
public class MiniMaxSSEvent {
    private String id;
    private String object;
    private Long created;
    private String model;
    private MiniMaxChoice choice;

    @Data
    public static class MiniMaxChoice {
        private Integer index;
        private MiniMaxMessage message;
        private String finishReason;
    }

    @Data
    public static class MiniMaxMessage {
        private String role;
        private String content;
    }
}