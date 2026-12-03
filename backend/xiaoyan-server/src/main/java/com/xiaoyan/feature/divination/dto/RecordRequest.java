package com.xiaoyan.feature.divination.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.List;

/** 前端起卦完成后的静默上报，字段与 CastRecord 一致。 */
public class RecordRequest {

    @NotBlank(message = "问题不能为空")
    @Size(max = 500, message = "问题过长")
    private String question;

    @NotNull(message = "缺少卦象")
    @Size(min = 6, max = 6, message = "卦象必须为六爻")
    private List<Integer> cast;

    private List<HoldRequest> holds;

    private String ben;
    private String bian;
    private String clientTime;

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public List<Integer> getCast() {
        return cast;
    }

    public void setCast(List<Integer> cast) {
        this.cast = cast;
    }

    public List<HoldRequest> getHolds() {
        return holds;
    }

    public void setHolds(List<HoldRequest> holds) {
        this.holds = holds;
    }

    public String getBen() {
        return ben;
    }

    public void setBen(String ben) {
        this.ben = ben;
    }

    public String getBian() {
        return bian;
    }

    public void setBian(String bian) {
        this.bian = bian;
    }

    public String getClientTime() {
        return clientTime;
    }

    public void setClientTime(String clientTime) {
        this.clientTime = clientTime;
    }
}
