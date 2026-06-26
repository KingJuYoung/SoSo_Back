package com.soso.domain.finance.services;

import com.soso.domain.finance.dao.FinanceDAO;
import com.soso.domain.finance.dto.FinanceDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class FinanceService {

    @Autowired
    private FinanceDAO financeDAO;

    /**
     * [장부 내역 목록 획득]
     * - 역할: DAO를 호출하여 유저의 장부 목록을 조회합니다.
     */
    public List<FinanceDTO> getFinanceList(int userSeq, Integer storeSeq, String startDate, String endDate, String type) {
        return financeDAO.getFinanceList(userSeq, storeSeq, startDate, endDate, type);
    }

    /**
     * [달력 렌더링용 일별 요약 통계 획득]
     * - 역할: DAO를 호출하여 날짜별 수익/지출 합계 목록을 가져옵니다.
     */
    public List<Map<String, Object>> getDailySummary(int userSeq, Integer storeSeq, String yearMonth) {
        return financeDAO.getDailySummary(userSeq, storeSeq, yearMonth);
    }

    /**
     * [영업 장부 단건 등록]
     * - 역할: 입력된 DTO 정보를 기반으로 finances DB 테이블에 단건 인서트 처리를 지시합니다.
     */
    public int insertFinance(FinanceDTO dto) {
        return financeDAO.insertFinance(dto);
    }
}
