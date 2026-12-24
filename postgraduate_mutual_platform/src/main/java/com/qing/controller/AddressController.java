package com.qing.controller;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.baomidou.mybatisplus.mapper.Wrapper;
import com.qing.common.R;
import com.qing.entity.AddressEntity;
import com.qing.service.AddressService;
import com.qing.utils.MPUtil;
import com.qing.utils.PageUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Date;
import java.util.Map;
import com.qing.dto.ResourceRequest;
import com.qing.security.*;
import javax.validation.Valid;


/**
 * 地址
 * 后端接口
 */
@RestController
@RequestMapping("/address")
public class AddressController {

    @Autowired
    private AddressService addressService;

    @Autowired
    private OwnershipService ownershipService;

    @Autowired
    private HtmlSanitizer htmlSanitizer;

    /**
     * 前端列表
     * @param params
     * @param address
     * @param request
     * @return
     */
    @RequestMapping("/list")
    public R list(@RequestParam Map<String, Object> params,AddressEntity address, HttpServletRequest request){
        Map<String, Object> safeParams = RequestQuery.sanitize(params, "userName", "phone", "isDefault");
        address = new AddressEntity();
        if (!CurrentUser.isAdmin(request)) {
            address.setUserId(CurrentUser.id(request));
            address.setUserRole(CurrentUser.role(request));
        }
        EntityWrapper<AddressEntity> ew = new EntityWrapper<AddressEntity>();
		PageUtils page = addressService.queryPage(safeParams, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, address), safeParams), safeParams));
        return R.ok().put("data", page);
    }

    /**
     * 后端列表
     * @param params
     * @param address
     * @param request
     * @return
     */
    @RequestMapping("/page")
    public R page(@RequestParam Map<String, Object> params,AddressEntity address, HttpServletRequest request){
        params = RequestQuery.sanitize(params, "userName", "phone", "isDefault");
        if (!CurrentUser.isAdmin(request)) {
            address.setUserId(CurrentUser.id(request));
            address.setUserRole(CurrentUser.role(request));
        }
        EntityWrapper<AddressEntity> ew = new EntityWrapper<AddressEntity>();
        PageUtils page = addressService.queryPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, address), params), params));
        return R.ok().put("data", page);
    }

    /**
     * 后端详情
     */
    @RequestMapping("/info/{id}")
    public R info(@PathVariable("id") Long id, HttpServletRequest request){
        AddressEntity address = address(id, request);
        return R.ok().put("data", address);
    }

    /**
     * 前端详情
     */
    @RequestMapping("/detail/{id}")
    public R detail(@PathVariable("id") Long id, HttpServletRequest request){
        AddressEntity address = address(id, request);
        return R.ok().put("data", address);
    }


    /**
     * 后端保存
     */
    @RequestMapping("/save")
    public R save(@Valid @RequestBody ResourceRequest.Address requestBody, HttpServletRequest request){
        return createAddress(requestBody, request);
    }

    private R createAddress(ResourceRequest.Address requestBody, HttpServletRequest request) {
        AddressEntity address = new AddressEntity();
        copy(requestBody, address);
        address.setId(new Date().getTime()+new Double(Math.floor(Math.random()*1000)).longValue());
        address.setUserId(CurrentUser.id(request));
        address.setUserRole(CurrentUser.role(request));
        address.setCreatedTime(new Date());
        address.setDelFlag("1");
        if("是".equals(address.getIsDefault())) {
            addressService.updateForSet("is_default='否'", new EntityWrapper<AddressEntity>()
                    .eq("user_id", CurrentUser.id(request)).eq("user_role", CurrentUser.role(request)));
        }
        addressService.insert(address);
        return R.ok();
    }
    
    /**
     * 前端保存
     */
    @RequestMapping("/add")
    public R add(@Valid @RequestBody ResourceRequest.Address requestBody, HttpServletRequest request){
        return createAddress(requestBody, request);
    }

    /**
     * 修改
     */
    @RequestMapping("/update")
    public R update(@Valid @RequestBody ResourceRequest.Address requestBody, HttpServletRequest request){
        AddressEntity address = address(requestBody.getId(), request);
        copy(requestBody, address);
        if("是".equals(address.getIsDefault())) {
            addressService.updateForSet("is_default='否'", new EntityWrapper<AddressEntity>()
                    .eq("user_id", address.getUserId()).eq("user_role", address.getUserRole()));
        }
        addressService.updateById(address);//全部更新
        return R.ok();
    }
    
    /**
     * 获取默认地址
     */
    @RequestMapping("/default")
    public R defaultAddress(HttpServletRequest request){
        Wrapper<AddressEntity> wrapper = new EntityWrapper<AddressEntity>().eq("is_default", "是")
                .eq("user_id", CurrentUser.id(request)).eq("user_role", CurrentUser.role(request));
        AddressEntity address = addressService.selectOne(wrapper);
        return R.ok().put("data", address);
    }

    /**
     * 删除
     */
    @RequestMapping("/delete")
    public R delete(@Valid @RequestBody ResourceRequest.Ids requestBody, HttpServletRequest request){
        ownershipService.requireOwned("address", requestBody.getIds(), request);
        addressService.deleteBatchIds(requestBody.getIds());
        return R.ok();
    }

    private void copy(ResourceRequest.Address source, AddressEntity target) {
        target.setDetailAddress(htmlSanitizer.plainText(source.getDetailAddress()));
        target.setUserName(htmlSanitizer.plainText(source.getUserName()));
        target.setPhone(source.getPhone());
        target.setIsDefault(source.getIsDefault());
    }

    private AddressEntity address(Long id, HttpServletRequest request) {
        ownershipService.requireOwned("address", id, request);
        AddressEntity address = addressService.selectById(id);
        if (address == null) throw new ApiException(404, "地址不存在");
        return address;
    }

}
