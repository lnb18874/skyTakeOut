package com.sky.service.impl;

import com.sky.entity.Orders;
import com.sky.mapper.OrderMapper;
import com.sky.mapper.UserMapper;
import com.sky.service.ReportService;
import com.sky.vo.TurnoverReportVO;
import com.sky.vo.UserReportVO;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class ReprotServiceImpl implements ReportService {

    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private UserMapper userMapper;

    /**
     * 营业额统计
     * @param begin
     * @param end
     * @return
     */
    @Override
    public TurnoverReportVO turnoverStatistics(LocalDate begin, LocalDate end) {
        List<LocalDate> dateList=new ArrayList<>();

        dateList.add(begin);
        while(!begin.equals(end)){
            begin=begin.plusDays(1);
            dateList.add(begin);
        }

        // 一次性按天分组查询，避免逐日多次访问数据库（N+1）；时间区间取左闭右开 [首日0点, 末日次日0点)
        LocalDateTime beginTime=LocalDateTime.of(dateList.get(0), LocalTime.MIN);
        LocalDateTime endTime=LocalDateTime.of(dateList.get(dateList.size()-1).plusDays(1), LocalTime.MIN);
        Map params=new HashMap();
        params.put("begin",beginTime);
        params.put("end",endTime);
        params.put("status", Orders.COMPLETED);
        List<Map<String, Object>> rows = orderMapper.sumGroupByDate(params);

        // 将结果转为 日期->营业额 的映射，GROUP BY 不会返回零营业额的日期
        Map<String, Double> turnoverMap = new HashMap<>();
        for(Map<String, Object> row : rows){
            Object turnoverObj = row.get("turnover");
            double value = turnoverObj == null ? 0 : ((Number) turnoverObj).doubleValue();
            turnoverMap.put(String.valueOf(row.get("date")), value);
        }

        // 按 dateList 顺序回填，没有订单的日期补 0
        List<Double> turnoverList = new ArrayList<>();
        for(LocalDate date : dateList){
            turnoverList.add(turnoverMap.getOrDefault(date.toString(), 0D));
        }

        return TurnoverReportVO
                .builder()
                .dateList(StringUtils.join(dateList,","))
                .turnoverList(StringUtils.join(turnoverList,","))
                .build();
    }

    @Override
    public UserReportVO userStatistics(LocalDate begin, LocalDate end) {

        List<LocalDate> dateList=new ArrayList<>();

        dateList.add(begin);
        while(!begin.equals(end)){
            begin=begin.plusDays(1);
            dateList.add(begin);
        }

        LocalDateTime beginTime=LocalDateTime.of(dateList.get(0), LocalTime.MIN);
        LocalDateTime endTime=LocalDateTime.of(dateList.get(dateList.size()-1).plusDays(1), LocalTime.MIN);

        // 基准：区间开始前的存量用户总数，作为累计用户量的起点（一次查询）
        Map baseParams=new HashMap();
        baseParams.put("end",beginTime);
        Integer base = userMapper.countByMap(baseParams);
        long totalUser = base == null ? 0 : base;

        // 每日新增用户（一次 GROUP BY 查询），无新增的日期不返回
        Map params=new HashMap();
        params.put("begin",beginTime);
        params.put("end",endTime);
        List<Map<String, Object>> rows = userMapper.countGroupByDate(params);
        Map<String, Integer> newMap = new HashMap<>();
        for(Map<String, Object> row : rows){
            Object countObj = row.get("count");
            int value = countObj == null ? 0 : ((Number) countObj).intValue();
            newMap.put(String.valueOf(row.get("date")), value);
        }

        // 按 dateList 顺序回填：新增无数据补 0，总用户 = 基准 + 逐日累加新增
        List<Integer> totalUserList = new ArrayList<>();
        List<Integer> newUserList = new ArrayList<>();
        for(LocalDate date : dateList){
            int newUser = newMap.getOrDefault(date.toString(), 0);
            totalUser += newUser;
            newUserList.add(newUser);
            totalUserList.add((int) totalUser);
        }

        return UserReportVO
                .builder()
                .dateList(StringUtils.join(dateList,","))
                .totalUserList(StringUtils.join(totalUserList,","))
                .newUserList(StringUtils.join(newUserList,","))
                .build();
    }
}
