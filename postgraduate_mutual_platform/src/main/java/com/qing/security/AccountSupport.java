package com.qing.security;

import com.qing.dto.AccountDto;
import com.qing.entity.StudentEntity;
import com.qing.entity.TeacherEntity;
import org.springframework.stereotype.Service;

@Service
public class AccountSupport {

    private final PasswordService passwordService;

    public AccountSupport(PasswordService passwordService) {
        this.passwordService = passwordService;
    }

    public StudentEntity register(AccountDto.StudentRegister request) {
        StudentEntity entity = new StudentEntity();
        entity.setUserName(request.getUserName());
        entity.setAccount(request.getAccount());
        entity.setPassword(passwordService.encode(request.getPassword()));
        entity.setAvatar(request.getAvatar());
        entity.setGender(request.getGender());
        entity.setMajor(request.getMajor());
        entity.setEmail(request.getEmail());
        entity.setPhone(request.getPhone());
        return entity;
    }

    public TeacherEntity register(AccountDto.TeacherRegister request) {
        TeacherEntity entity = new TeacherEntity();
        entity.setUserName(request.getUserName());
        entity.setAccount(request.getAccount());
        entity.setPassword(passwordService.encode(request.getPassword()));
        entity.setAvatar(request.getAvatar());
        entity.setGender(request.getGender());
        entity.setPosition(request.getPosition());
        entity.setEmail(request.getEmail());
        entity.setPhone(request.getPhone());
        return entity;
    }

    public StudentEntity update(StudentEntity entity, AccountDto.StudentUpdate request, boolean admin) {
        entity.setUserName(request.getUserName());
        entity.setAvatar(request.getAvatar());
        entity.setGender(request.getGender());
        entity.setMajor(request.getMajor());
        entity.setEmail(request.getEmail());
        entity.setPhone(request.getPhone());
        if (admin) {
            if (request.getMoney() != null) {
                entity.setMoney(request.getMoney());
            }
            if (request.getStatus() != null) {
                entity.setStatus(request.getStatus());
            }
        }
        return entity;
    }

    public TeacherEntity update(TeacherEntity entity, AccountDto.TeacherUpdate request, boolean admin) {
        entity.setUserName(request.getUserName());
        entity.setAvatar(request.getAvatar());
        entity.setGender(request.getGender());
        entity.setPosition(request.getPosition());
        entity.setEmail(request.getEmail());
        entity.setPhone(request.getPhone());
        if (admin) {
            if (request.getMoney() != null) {
                entity.setMoney(request.getMoney());
            }
            if (request.getStatus() != null) {
                entity.setStatus(request.getStatus());
            }
        }
        return entity;
    }
}
