package com.xiaoyan.feature.divination.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyan.common.BusinessException;
import com.xiaoyan.feature.divination.dto.RecordRequest;
import com.xiaoyan.feature.divination.dto.RecordVO;
import com.xiaoyan.feature.divination.entity.CastingRecord;
import com.xiaoyan.feature.divination.mapper.CastingRecordMapper;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CastingRecordService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final CastingRecordMapper mapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public CastingRecordService(CastingRecordMapper mapper) {
        this.mapper = mapper;
    }

    public Long save(Long userId, RecordRequest request) {
        if (request.getCast() == null || request.getCast().size() != 6
                || !request.getCast().stream().allMatch(v -> v != null && v >= 6 && v <= 9)) {
            throw new BusinessException(400, "卦象数据不合法");
        }
        CastingRecord entity = new CastingRecord();
        entity.setUserId(userId);
        entity.setQuestion(request.getQuestion().trim());
        entity.setBen(request.getBen());
        entity.setBian(request.getBian());
        entity.setClientTime(request.getClientTime());
        try {
            entity.setCastJson(objectMapper.writeValueAsString(request.getCast()));
            entity.setHoldsJson(request.getHolds() == null ? "[]" : objectMapper.writeValueAsString(request.getHolds()));
        } catch (Exception e) {
            throw new BusinessException(400, "记录序列化失败");
        }
        mapper.insert(entity);
        return entity.getId();
    }

    /** 为后续跨端同步预留；当前前端历史仍只读写 localStorage。 */
    public List<RecordVO> list(Long userId, int limit) {
        List<CastingRecord> rows = mapper.selectList(new LambdaQueryWrapper<CastingRecord>()
                .eq(CastingRecord::getUserId, userId)
                .orderByDesc(CastingRecord::getId)
                .last("LIMIT " + Math.max(1, Math.min(limit, 200))));
        return rows.stream().map(this::toVO).collect(Collectors.toList());
    }

    private RecordVO toVO(CastingRecord row) {
        List<Integer> cast;
        try {
            cast = objectMapper.readValue(row.getCastJson(), new TypeReference<List<Integer>>() { });
        } catch (Exception e) {
            cast = Collections.emptyList();
        }
        String created = row.getCreatedAt() == null ? "" : row.getCreatedAt().format(FORMATTER);
        return new RecordVO(row.getId(), row.getQuestion(), cast, row.getBen(), row.getBian(),
                row.getClientTime(), created);
    }
}
