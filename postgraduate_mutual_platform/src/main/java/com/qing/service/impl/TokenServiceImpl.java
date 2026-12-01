
package com.qing.service.impl;


import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.baomidou.mybatisplus.mapper.Wrapper;
import com.baomidou.mybatisplus.plugins.Page;
import com.baomidou.mybatisplus.service.impl.ServiceImpl;
import com.qing.dao.TokenDao;
import com.qing.entity.TokenEntity;
import com.qing.service.TokenService;
import com.qing.utils.CommonUtil;
import com.qing.utils.PageUtils;
import com.qing.utils.Query;
import org.springframework.stereotype.Service;

import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.security.SecureRandom;
import java.util.Base64;


@Service
public class TokenServiceImpl extends ServiceImpl<TokenDao, TokenEntity> implements TokenService {


	@Override
	public String generateToken(Long userId,String account, String tableName, String role) {
		TokenEntity tokenEntity = this.selectOne(new EntityWrapper<TokenEntity>().eq("user_id", userId).eq("role", role));
		byte[] random = new byte[32];
		new SecureRandom().nextBytes(random);
		String token = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
		Calendar cal = Calendar.getInstance();   
	    cal.setTime(new Date());   
	    cal.add(Calendar.HOUR_OF_DAY, 1);
		Date now = new Date();
		if(tokenEntity!=null) {
			tokenEntity.setToken(token);
			tokenEntity.setExpiredTime(cal.getTime());
			this.updateById(tokenEntity);
		} else {
			TokenEntity newToken = new TokenEntity(userId,account, tableName, role, token, cal.getTime());
			newToken.setCreatedTime(now);
			this.insert(newToken);
		}
		return token;
	}

	@Override
	public TokenEntity getTokenEntity(String token) {
		TokenEntity tokenEntity = this.selectOne(new EntityWrapper<TokenEntity>().eq("token", token));
		if(tokenEntity == null || tokenEntity.getExpiredTime().getTime()<new Date().getTime()) {
			return null;
		}
		return tokenEntity;
	}

	@Override
	public void revokeToken(Long userId, String role) {
		this.delete(new EntityWrapper<TokenEntity>().eq("user_id", userId).eq("role", role));
	}

}
