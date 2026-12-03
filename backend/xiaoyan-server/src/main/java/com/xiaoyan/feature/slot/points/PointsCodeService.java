package com.xiaoyan.feature.slot.points;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xiaoyan.common.BusinessException;
import com.xiaoyan.feature.slot.account.entity.LaohujiAccount;
import com.xiaoyan.feature.slot.account.mapper.LaohujiAccountMapper;
import com.xiaoyan.feature.slot.points.dto.PointsCodeVO;
import com.xiaoyan.feature.slot.points.entity.PointsCode;
import com.xiaoyan.feature.slot.points.mapper.PointsCodeMapper;
import com.xiaoyan.feature.slot.config.SlotConfigService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 积分兑换码：管理员生成（设置积分数）→ 复制发给用户 → 用户登录后兑换。
 * 兑换用条件更新 used_by IS NULL 保证一个兑换码只能成功一次；积分入账与标记使用同一事务。
 */
@Service
public class PointsCodeService {

    private static final char[] ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int MAX_POINTS = 100000;

    private final PointsCodeMapper codeMapper;
    private final LaohujiAccountMapper accountMapper;
    private final SlotConfigService configService;

    public PointsCodeService(PointsCodeMapper codeMapper, LaohujiAccountMapper accountMapper,
                             SlotConfigService configService) {
        this.codeMapper = codeMapper;
        this.accountMapper = accountMapper;
        this.configService = configService;
    }

    /** 管理员生成兑换码，返回可直接复制的明文。 */
    public PointsCodeVO generate(Long adminId, Integer points) {
        if (points == null || points < 1 || points > MAX_POINTS) {
            throw new BusinessException(400, "积分数必须在 1 ~ " + MAX_POINTS + " 之间");
        }
        PointsCode entity = new PointsCode();
        entity.setPoints(points);
        entity.setCreatedBy(adminId);
        for (int i = 0; i < 10; i++) {
            entity.setCode(randomCode());
            try {
                codeMapper.insert(entity);
                return new PointsCodeVO(entity);
            } catch (DuplicateKeyException ignored) {
                // 极小概率重号，换一个再试
            }
        }
        throw new BusinessException(500, "兑换码生成失败，请重试");
    }

    /** 管理端兑换码列表：按创建时间倒序，最多 100 条。 */
    public List<PointsCodeVO> list() {
        List<PointsCode> rows = codeMapper.selectList(new LambdaQueryWrapper<PointsCode>()
                .orderByDesc(PointsCode::getId)
                .last("limit 100"));
        List<PointsCodeVO> result = new ArrayList<>();
        for (PointsCode row : rows) {
            result.add(new PointsCodeVO(row));
        }
        return result;
    }

    /** 普通用户兑换：兑换码存在、未使用，积分原子入账。 */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> redeem(Long userId, String rawCode) {
        String code = rawCode == null ? "" : rawCode.trim()
                .replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
        PointsCode entity = codeMapper.selectOne(
                new LambdaQueryWrapper<PointsCode>().eq(PointsCode::getCode, code));
        if (entity == null) {
            throw new BusinessException(400, "兑换码不存在，请检查后重试");
        }
        if (entity.getUsedBy() != null) {
            throw new BusinessException(400, "该兑换码已被兑换");
        }

        int claimed = codeMapper.update(null, new LambdaUpdateWrapper<PointsCode>()
                .eq(PointsCode::getId, entity.getId())
                .isNull(PointsCode::getUsedBy)
                .set(PointsCode::getUsedBy, userId)
                .set(PointsCode::getUsedAt, LocalDateTime.now()));
        if (claimed == 0) {
            throw new BusinessException(400, "该兑换码已被兑换");
        }

        ensureAccount(userId);
        accountMapper.update(null, new LambdaUpdateWrapper<LaohujiAccount>()
                .eq(LaohujiAccount::getUserId, userId)
                .setSql("points = points + " + entity.getPoints()));
        LaohujiAccount after = accountMapper.selectOne(
                new LambdaQueryWrapper<LaohujiAccount>().eq(LaohujiAccount::getUserId, userId));

        Map<String, Object> data = new HashMap<>();
        data.put("code", entity.getCode());
        data.put("granted", entity.getPoints());
        data.put("points", after.getPoints());
        return data;
    }

    private void ensureAccount(Long userId) {
        LaohujiAccount account = accountMapper.selectOne(
                new LambdaQueryWrapper<LaohujiAccount>().eq(LaohujiAccount::getUserId, userId));
        if (account != null) {
            return;
        }
        account = new LaohujiAccount();
        account.setUserId(userId);
        account.setPoints(configService.current().economy.initialPoints);
        try {
            accountMapper.insert(account);
        } catch (Exception e) {
            account = accountMapper.selectOne(
                    new LambdaQueryWrapper<LaohujiAccount>().eq(LaohujiAccount::getUserId, userId));
            if (account == null) {
                throw e;
            }
        }
    }

    private static String randomCode() {
        StringBuilder sb = new StringBuilder("SYG-");
        for (int block = 0; block < 3; block++) {
            if (block > 0) {
                sb.append('-');
            }
            for (int i = 0; i < 4; i++) {
                sb.append(ALPHABET[RANDOM.nextInt(ALPHABET.length)]);
            }
        }
        return sb.toString();
    }
}
