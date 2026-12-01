package com.qing.dao;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface OwnedResourceDao {

    @Select("SELECT COUNT(1) FROM ${tableName} WHERE id = #{id} AND ${ownerColumn} = #{ownerId}")
    long countOwned(@Param("tableName") String tableName, @Param("ownerColumn") String ownerColumn,
                    @Param("id") Long id, @Param("ownerId") Long ownerId);

    @Update("UPDATE ${tableName} SET status = #{status} WHERE id = #{id} AND ${ownerColumn} = #{ownerId}")
    int updateOwnedStatus(@Param("tableName") String tableName, @Param("ownerColumn") String ownerColumn,
                          @Param("id") Long id, @Param("ownerId") Long ownerId, @Param("status") String status);
}
