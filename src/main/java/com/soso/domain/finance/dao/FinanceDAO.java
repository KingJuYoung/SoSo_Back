package com.soso.domain.finance.dao;

import com.soso.domain.finance.dto.FinanceDTO;
import org.apache.ibatis.session.SqlSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class FinanceDAO {

    @Autowired
    private SqlSession sql;

    /**
     * [장부 내역 목록 획득]
     * - 호출 매퍼: FinanceMapper.getFinanceList
     * - 파라미터: userSeq, storeSeq, startDate, endDate, type 을 맵(HashMap)에 포장하여 전달
     */
    public List<FinanceDTO> getFinanceList(int userSeq, Integer storeSeq, String startDate, String endDate, String type) {
        Map<String, Object> params = new HashMap<>();
        params.put("userSeq", userSeq);
        params.put("storeSeq", storeSeq);
        params.put("startDate", startDate);
        params.put("endDate", endDate);
        params.put("type", type);
        return sql.selectList("FinanceMapper.getFinanceList", params);
    }

    /**
     * [달력 렌더링용 일별 요약 통계 획득]
     * - 호출 매퍼: FinanceMapper.getDailySummary
     * - 파라미터: userSeq, storeSeq, yearMonth (HashMap 전송)
     */
    public List<Map<String, Object>> getDailySummary(int userSeq, Integer storeSeq, String yearMonth) {
        Map<String, Object> params = new HashMap<>();
        params.put("userSeq", userSeq);
        params.put("storeSeq", storeSeq);
        params.put("yearMonth", yearMonth);
        return sql.selectList("FinanceMapper.getDailySummary", params);
    }

    /**
     * [장부 매출/지출 단건 등록]
     * - 호출 매퍼: FinanceMapper.insertFinance
     * - 파라미터: DDTO 객체 직접 바인딩
     */
    public int insertFinance(FinanceDTO dto) {
        return sql.insert("FinanceMapper.insertFinance", dto);
    }
}
