package com.qing.service;

import com.qing.entity.CommodityEntity;
import com.qing.entity.MaterialEntity;
import com.qing.security.ApiException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class ProductOrderService {

    private final CommodityService commodityService;
    private final MaterialService materialService;

    public ProductOrderService(CommodityService commodityService, MaterialService materialService) {
        this.commodityService = commodityService;
        this.materialService = materialService;
    }

    public Product requireProduct(String tableName, Long id) {
        if ("commodity".equals(tableName)) {
            CommodityEntity commodity = commodityService.selectById(id);
            if (commodity == null) throw new ApiException(404, "商品不存在");
            return new Product(commodity.getName(), commodity.getPicture(), commodity.getPrice());
        }
        if ("material".equals(tableName)) {
            MaterialEntity material = materialService.selectById(id);
            if (material == null) throw new ApiException(404, "资料不存在");
            return new Product(material.getTitle(), material.getPicture(), material.getPrice());
        }
        throw new ApiException(400, "商品类型不正确");
    }

    public static class Product {
        private final String name;
        private final String picture;
        private final BigDecimal price;

        private Product(String name, String picture, BigDecimal price) {
            this.name = name;
            this.picture = picture;
            this.price = price;
        }

        public String getName() {
            return name;
        }

        public String getPicture() {
            return picture;
        }

        public BigDecimal getPrice() {
            return price;
        }
    }
}
