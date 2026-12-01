package com.qing.controller;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.baomidou.mybatisplus.mapper.Wrapper;
import com.qing.common.R;
import com.qing.entity.ChatEntity;
import com.qing.service.ChatService;
import com.qing.utils.MPUtil;
import com.qing.utils.PageUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Date;
import java.util.Map;
import com.qing.dto.ResourceRequest;
import com.qing.security.*;
import javax.validation.Valid;


@RestController
@RequestMapping("/chat")
public class ChatController {
    @Autowired
    private ChatService chatService;

    @Autowired
    private OwnershipService ownershipService;

    @Autowired
    private HtmlSanitizer htmlSanitizer;
    

    /**
     * 后端列表
     */
    @RequestMapping("/page")
    public R page(@RequestParam Map<String, Object> params, HttpServletRequest request){
        Map<String, Object> safeParams = RequestQuery.sanitize(params, "userId", "isReply", "ask", "reply", "addTime", "add_time");
        if (!CurrentUser.isAdmin(request)) {
            safeParams.remove("userId");
        }
        // 直接使用 params 构建查询条件，避免 ChatEntity 类型转换错误
        EntityWrapper<ChatEntity> ew = new EntityWrapper<ChatEntity>();
        // 处理 isReply 参数
        if (params.containsKey("isReply")) {
            ew.eq("is_reply", params.get("isReply"));
        }
        // 处理 userId 参数
        if (safeParams.containsKey("userId")) {
            Object userId = safeParams.get("userId");
            if (userId != null && !"null".equals(userId)) {
                try {
                    ew.eq("user_id", Long.parseLong(userId.toString()));
                } catch (NumberFormatException e) {
                    // 忽略无效的 userId
                }
            }
        }
        if (!CurrentUser.isAdmin(request)) {
            ew.eq("user_id", CurrentUser.id(request));
        }
        PageUtils page = chatService.queryPage(safeParams, MPUtil.sort(MPUtil.between(ew, safeParams), safeParams));
        return R.ok().put("data", page);
    }
    
    /**
     * 前端列表
     */
    @RequestMapping("/list")
    public R list(@RequestParam Map<String, Object> params,ChatEntity chat, HttpServletRequest request){
        params = RequestQuery.sanitize(params, "isReply", "ask", "reply", "addTime", "add_time");
        if (!CurrentUser.isAdmin(request)) {
            chat.setUserId(CurrentUser.id(request));
        }
        EntityWrapper<ChatEntity> ew = new EntityWrapper<ChatEntity>();
		PageUtils page = chatService.queryPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, chat), params), params));
        return R.ok().put("data", page);
    }


    /**
     * 后端详情
     */
    @RequestMapping("/info/{id}")
    public R info(@PathVariable("id") Long id, HttpServletRequest request){
        ChatEntity chat = chat(id, request);
        return R.ok().put("data", chat);
    }


    /**
     * 后端保存
     */
    @RequestMapping("/save")
    public R save(@Valid @RequestBody ResourceRequest.Chat requestBody, HttpServletRequest request){
        if (!CurrentUser.isAdmin(request)) {
            throw new ApiException(403, "仅管理员可回复客服消息");
        }
        if (requestBody.getUserId() == null || requestBody.getReply() == null || requestBody.getReply().trim().isEmpty()) {
            throw new ApiException(400, "回复对象和内容不能为空");
        }
        ChatEntity chat = new ChatEntity();
        chat.setUserId(requestBody.getUserId());
        chat.setReply(htmlSanitizer.plainText(requestBody.getReply()));
    	chat.setId(new Date().getTime()+new Double(Math.floor(Math.random()*1000)).longValue());
		chat.setAddTime(new Date());
    	if(StringUtils.isNotBlank(chat.getAsk())) {
            Object userIdObj = CurrentUser.id(request);
            if (userIdObj != null) {
                Long userId = (Long) userIdObj;
                chatService.updateForSet("is_reply=0", new EntityWrapper<ChatEntity>().eq("user_id", userId));
                chat.setUserId(userId);
                chat.setIsReply(1);
            }
    	}
    	if(StringUtils.isNotBlank(chat.getReply())) {
            // 确保 userId 不为 null
            if (chat.getUserId() != null) {
                chatService.updateForSet("is_reply=0", new EntityWrapper<ChatEntity>().eq("user_id", chat.getUserId()));
                Object adminIdObj = CurrentUser.id(request);
                if (adminIdObj != null) {
                    chat.setAdminId((Long) adminIdObj);
                }
            }
    	}
        chatService.insert(chat);
        return R.ok();
    }

    /**
     * 发布聊天消息
     * @param chat
     * @param request
     * @return
     */
    @RequestMapping("/add")
    public R add(@Valid @RequestBody ResourceRequest.Chat requestBody, HttpServletRequest request){
        if (requestBody.getAsk() == null || requestBody.getAsk().trim().isEmpty()) {
            throw new ApiException(400, "消息内容不能为空");
        }
        ChatEntity chat = new ChatEntity();
        chat.setAsk(htmlSanitizer.plainText(requestBody.getAsk()));
        chat.setId(new Date().getTime()+new Double(Math.floor(Math.random()*1000)).longValue());
        Object userIdObj = CurrentUser.id(request);
        if (userIdObj != null) {
            chat.setUserId((Long) userIdObj);
            if(StringUtils.isNotBlank(chat.getAsk())) {
                chatService.updateForSet("is_reply=0", new EntityWrapper<ChatEntity>().eq("user_id", userIdObj));
                chat.setIsReply(1);
            }
        }
        if(StringUtils.isNotBlank(chat.getReply())) {
            // 确保 userId 不为 null
            if (chat.getUserId() != null) {
                chatService.updateForSet("is_reply=0", new EntityWrapper<ChatEntity>().eq("user_id", chat.getUserId()));
                Object adminIdObj = CurrentUser.id(request);
                if (adminIdObj != null) {
                    chat.setAdminId((Long) adminIdObj);
                }
            }
        }
        chatService.insert(chat);
        return R.ok();
    }

    /**
     * 修改
     */
    @RequestMapping("/update")
    public R update(@Valid @RequestBody ResourceRequest.Chat requestBody, HttpServletRequest request){
        ChatEntity chat = chat(requestBody.getId(), request);
        if (CurrentUser.isAdmin(request)) {
            chat.setReply(htmlSanitizer.plainText(requestBody.getReply()));
            chat.setAdminId(CurrentUser.id(request));
            chat.setIsReply(0);
        } else {
            chat.setAsk(htmlSanitizer.plainText(requestBody.getAsk()));
        }
        chatService.updateById(chat);//全部更新
        return R.ok();
    }
    

    /**
     * 删除
     */
    @RequestMapping("/delete")
    public R delete(@Valid @RequestBody ResourceRequest.Ids requestBody, HttpServletRequest request){
        for (Long id : requestBody.getIds()) {
            chat(id, request);
        }
        chatService.deleteBatchIds(requestBody.getIds());
        return R.ok();
    }

    private ChatEntity chat(Long id, HttpServletRequest request) {
        ownershipService.requireOwned("chat", id, request);
        ChatEntity chat = chatService.selectById(id);
        if (chat == null) throw new ApiException(404, "消息不存在");
        return chat;
    }
}
