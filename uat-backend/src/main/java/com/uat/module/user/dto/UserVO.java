package com.uat.module.user.dto;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class UserVO {

    private Long id;
    private String username;
    private String realName;
    private String email;
    private String systemRole;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
