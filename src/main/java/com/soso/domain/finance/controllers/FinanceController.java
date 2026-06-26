package com.soso.domain.finance.controllers;

import com.soso.domain.finance.dto.FinanceDTO;
import com.soso.domain.finance.services.FinanceService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/finance")
public class FinanceController {

    @Autowired
    private FinanceService financeService;

    /**
     * [영업 일지 장부 내역 조회 API]
     * - HTTP Method: GET
     * - URL: /api/finance/list?storeSeq=매장번호&startDate=시작일&endDate=종료일&type=ALL/INCOME/EXPENSE
     * - 데이터 송수신 흐름:
     *   1. JWT 토큰을 해독하는 인터셉터 단계를 거쳐 `HttpServletRequest` 속성으로 세팅된 `user_seq` 값을 추출해 타입 캐스팅합니다.
     *   2. 프론트엔드에서 보낸 날짜 필터링 범위와 구분(수익/지출/전체) 파라미터를 파라미터 바인딩으로 받습니다.
     *   3. Service -> DAO -> MyBatis(FinanceMapper.xml) 동적 쿼리를 실행해 장부 기록 목록을 수집합니다.
     * 
     * @param request 토큰 정보가 바인딩된 서블릿 리퀘스트 객체
     * @param storeSeq 매장 번호 (선택)
     * @param startDate 조회 범위 시작일 (선택)
     * @param endDate 조회 범위 종료일 (선택)
     * @param type 장부 구분 (수익: INCOME / 지출: EXPENSE / 전체: ALL)
     * @return 검색된 장부 정보 목록 (List<FinanceDTO>)
     */
    @GetMapping("/list")
    public ResponseEntity<List<FinanceDTO>> getFinanceList(
            HttpServletRequest request,
            @RequestParam(required = false) Integer storeSeq,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String type) {
        
        Long userSeqLong = (Long) request.getAttribute("user_seq");
        int userSeq = userSeqLong.intValue();
        
        List<FinanceDTO> list = financeService.getFinanceList(userSeq, storeSeq, startDate, endDate, type);
        return ResponseEntity.ok(list);
    }

    /**
     * [캘린더용 일별 매출/지출 요약 조회 API]
     * - HTTP Method: GET
     * - URL: /api/finance/daily-summary?storeSeq=매장번호&yearMonth=YYYY-MM
     * - 데이터 송수신 흐름:
     *   지정 년월(yearMonth) 파라미터를 받아, 해당 월에 속하는 모든 일자별 매출 합계(totalIncome)와 지출 합계(totalExpense)를 
     *   MyBatis 집계 함수를 통해 그룹화(Group by target_date) 조회해 옵니다.
     * 
     * @param yearMonth 조회 대상 년월 (예: "2026-06") (필수)
     */
    @GetMapping("/daily-summary")
    public ResponseEntity<List<Map<String, Object>>> getDailySummary(
            HttpServletRequest request,
            @RequestParam(required = false) Integer storeSeq,
            @RequestParam String yearMonth) {
        
        Long userSeqLong = (Long) request.getAttribute("user_seq");
        int userSeq = userSeqLong.intValue();
        
        List<Map<String, Object>> summary = financeService.getDailySummary(userSeq, storeSeq, yearMonth);
        return ResponseEntity.ok(summary);
    }

    /**
     * [장부 매출 수동 등록 API]
     * - HTTP Method: POST
     * - URL: /api/finance
     * - 데이터 송수신 흐름:
     *   1. 프론트엔드가 JSON body 형태로 전송한 DTO 데이터를 수신합니다.
     *   2. 로그인 회원의 고유 ID를 DTO에 수동 세팅하여 DB finances 테이블에 insert를 요청합니다.
     * 
     * @param dto 등록할 장부 내역 객체 (Json Body 매핑)
     * @return 성공 시 200 OK 및 성공 메시지, 실패 시 400 Bad Request
     */
    @PostMapping
    public ResponseEntity<?> insertFinance(
            HttpServletRequest request,
            @RequestBody FinanceDTO dto) {
        
        Long userSeqLong = (Long) request.getAttribute("user_seq");
        if (userSeqLong == null) {
            return ResponseEntity.status(401).body(Map.of("error", "로그인이 필요합니다."));
        }
        dto.setUserSeq(userSeqLong.intValue());
        
        int result = financeService.insertFinance(dto);
        if (result > 0) {
            return ResponseEntity.ok(Map.of("message", "영업 일지가 성공적으로 등록되었습니다."));
        } else {
            return ResponseEntity.badRequest().body(Map.of("error", "등록에 실패했습니다."));
        }
    }
}
