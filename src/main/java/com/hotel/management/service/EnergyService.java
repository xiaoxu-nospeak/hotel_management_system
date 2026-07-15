package com.hotel.management.service;

import com.hotel.management.dto.EnergyRecordRequest;
import com.hotel.management.entity.EnergyConsumption;
import com.hotel.management.entity.Room;
import com.hotel.management.enums.MeterType;
import com.hotel.management.repository.EnergyConsumptionRepository;
import com.hotel.management.repository.RoomRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

import static com.hotel.management.util.BigDecimalHelper.toBigDecimal;

@Service
@RequiredArgsConstructor
public class EnergyService {

    private final EnergyConsumptionRepository energyRepository;
    private final RoomRepository roomRepository;

    public List<EnergyConsumption> findByDateRange(LocalDate start, LocalDate end) {
        return energyRepository.findByReadingDateBetween(start, end);
    }

    public List<EnergyConsumption> findByRoomAndDateRange(Long roomId, LocalDate start, LocalDate end) {
        return energyRepository.findByRoomIdAndReadingDateBetween(roomId, start, end);
    }

    @Transactional
    public EnergyConsumption create(EnergyRecordRequest request) {
        EnergyConsumption ec = new EnergyConsumption();
        ec.setMeterType(request.getMeterType());
        ec.setConsumptionValue(request.getConsumptionValue());
        ec.setUnit(request.getMeterType().getUnit());
        ec.setUnitCost(request.getUnitCost());
        ec.setTotalCost(request.getConsumptionValue().multiply(request.getUnitCost()).setScale(2, RoundingMode.HALF_UP));
        ec.setReadingDate(request.getReadingDate());
        ec.setRemark(request.getRemark());

        if (request.getRoomId() != null) {
            Room room = roomRepository.findById(request.getRoomId())
                    .orElseThrow(() -> new EntityNotFoundException("房间不存在: " + request.getRoomId()));
            ec.setRoom(room);
        }
        return energyRepository.save(ec);
    }

    /**
     * 按能源类型汇总（指定日期范围内各类型的用量和费用）
     */
    public List<Map<String, Object>> getSummaryByType(LocalDate start, LocalDate end) {
        List<Object[]> rows = energyRepository.sumByMeterTypeInRange(start, end);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Object[] row : rows) {
            Map<String, Object> map = new LinkedHashMap<>();
            MeterType type = (MeterType) row[0];
            map.put("meterType", type.name());
            map.put("meterLabel", type.getLabel());
            map.put("unit", type.getUnit());
            map.put("totalConsumption", toBigDecimal(row[1]));
            map.put("totalCost", toBigDecimal(row[2]));
            result.add(map);
        }
        return result;
    }

    /**
     * 按房间汇总能耗费用排行（找出高能耗房间）
     */
    public List<Map<String, Object>> getCostRankingByRoom(LocalDate start, LocalDate end) {
        List<Object[]> rows = energyRepository.sumCostByRoomInRange(start, end);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Object[] row : rows) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("roomId", row[0]);
            map.put("roomNumber", row[1]);
            map.put("totalCost", toBigDecimal(row[2]));
            result.add(map);
        }
        return result;
    }

    /**
     * 月度趋势（按月+能源类型汇总）
     */
    public List<Map<String, Object>> getMonthlyTrend(LocalDate start, LocalDate end) {
        List<Object[]> rows = energyRepository.monthlyTrendByType(start, end);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Object[] row : rows) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("year", row[0]);
            map.put("month", row[1]);
            MeterType type = (MeterType) row[2];
            map.put("meterType", type.name());
            map.put("meterLabel", type.getLabel());
            map.put("totalConsumption", toBigDecimal(row[3]));
            map.put("totalCost", toBigDecimal(row[4]));
            result.add(map);
        }
        return result;
    }
}
