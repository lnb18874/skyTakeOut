package com.sky.mapper;

import com.sky.entity.User;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface UserMapper {

    @Select("select * from user where openid = #{openid}")
    User getByOpenId(String openid);

    void insert(User user);

    @Select("select * from user where id = #{userId}")
    User getById(Long userId);

    /**
     * 按日期分组统计每日新增用户数（注册数），避免逐日多次查询（N+1）
     * @param map 需包含 begin、end（左闭右开）
     * @return 每行含 date(yyyy-MM-dd) 与 count，仅返回有新增的日期
     */
    List<Map<String, Object>> countGroupByDate(Map map);

    /**
     * 按条件统计用户总数，用于获取累计用户量的存量基准
     * @param map 可包含 begin、end（左闭右开）
     * @return 符合条件的用户数
     */
    Integer countByMap(Map map);
}
