package com.qing.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.qing.entity.AdminEntity;
import com.qing.entity.StudentEntity;
import com.qing.entity.TeacherEntity;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

@Data
public class UserView {
    private Long id;
    private String userName;
    private String account;
    private String avatar;
    private String gender;
    private String major;
    private String position;
    private String email;
    private String phone;
    private BigDecimal money;
    private String status;
    @JsonFormat(locale = "zh", timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createdTime;

    public static UserView of(StudentEntity entity) {
        UserView view = base(entity.getId(), entity.getUserName(), entity.getAccount(), entity.getAvatar(),
                entity.getGender(), entity.getEmail(), entity.getPhone(), entity.getCreatedTime());
        view.setMajor(entity.getMajor());
        view.setMoney(entity.getMoney());
        view.setStatus(entity.getStatus());
        return view;
    }

    public static UserView of(TeacherEntity entity) {
        UserView view = base(entity.getId(), entity.getUserName(), entity.getAccount(), entity.getAvatar(),
                entity.getGender(), entity.getEmail(), entity.getPhone(), entity.getCreatedTime());
        view.setPosition(entity.getPosition());
        view.setMoney(entity.getMoney());
        view.setStatus(entity.getStatus());
        return view;
    }

    public static UserView of(AdminEntity entity) {
        return base(entity.getId(), entity.getUserName(), entity.getAccount(), entity.getAvatar(),
                entity.getGender(), entity.getEmail(), entity.getPhone(), entity.getCreatedTime());
    }

    private static UserView base(Long id, String userName, String account, String avatar, String gender,
                                 String email, String phone, Date createdTime) {
        UserView view = new UserView();
        view.setId(id);
        view.setUserName(userName);
        view.setAccount(account);
        view.setAvatar(avatar);
        view.setGender(gender);
        view.setEmail(email);
        view.setPhone(phone);
        view.setCreatedTime(createdTime);
        return view;
    }
}
