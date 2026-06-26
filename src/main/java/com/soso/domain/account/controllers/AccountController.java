package com.soso.domain.account.controllers;

import com.soso.domain.account.dto.AccountRelationRequestDto;
import com.soso.domain.account.dto.AccountRelationResponseDto;
import com.soso.domain.account.dto.AccountSearchResponseDto;
import com.soso.domain.account.dto.ItemResponseDto;
import com.soso.domain.account.services.AccountService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @file AccountController.java
 * @description 거래처(파트너사) 관련 API를 제공하는 컨트롤러입니다.
 */
@RestController
@RequestMapping("/api/account")
public class AccountController {

    private static final Logger logger = LoggerFactory.getLogger(AccountController.class);

    // 비즈니스 로직을 처리하는 AccountService 주입
    @Autowired
    private AccountService accountService;

    /**
     * [거래처 검색 API]
     * - 기능: PARTNER(도매/제휴사) 권한을 가진 유저의 매장을 업체명 또는 사업자 번호로 검색합니다.
     * - HTTP Method: GET
     * - URL: /api/account/search?searchTerm=검색어
     * - 데이터 송수신 흐름:
     *   1. 프론트엔드가 쿼리 파라미터(searchTerm)에 검색어(업체명/사업자번호)를 담아 요청을 보냅니다.
     *   2. Controller가 이를 받아 Service의 searchAccounts()를 호출합니다.
     *   3. DAO를 거쳐 MyBatis(account-mapper.xml)에서 LIKE 조건을 활용해 DB를 검색합니다.
     *   4. 검색된 결과를 DTO 리스트(AccountSearchResponseDto) 형식으로 반환받아 프론트엔드에 200 OK와 함께 JSON으로 제공합니다.
     * 
     * @param searchTerm 업체명 또는 사업자 번호 (예: "소소" 또는 "123-45-67890")
     * @return 검색된 거래처 정보 리스트와 검색 결과 개수를 담은 Map 객체
     */
    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> searchPartnerStores(@RequestParam("searchTerm") String searchTerm) {
        logger.info("거래처 검색 요청: {}", searchTerm);
        
        List<AccountSearchResponseDto> results = accountService.searchAccounts(searchTerm);
        
        Map<String, Object> response = new HashMap<>();
        response.put("results", results); // 검색 결과 데이터 리스트
        response.put("count", results.size()); // 결과 건수
        
        return ResponseEntity.ok(response);
    }

    /**
     * [전체 거래처 조회 및 지역 필터 API]
     * - 기능: 시스템 내 활성화(ACTIVE)된 모든 PARTNER(거래처) 매장을 조회하며, 검색어 및 시/도, 구/군 필터를 적용할 수 있습니다.
     * - HTTP Method: GET
     * - URL: /api/account/all-partners?searchTerm=검색어&city=서울시&district=강남구
     * - 데이터 송수신 흐름:
     *   1. 프론트엔드에서 필터 조건(검색어, 시/도, 구/군)을 쿼리 스트링으로 전달합니다. (생략 가능)
     *   2. Service 및 DAO로 필터 조건을 파라미터 맵(Map)으로 포장하여 전달합니다.
     *   3. MyBatis 동적 쿼리(<if>)를 통해 조건에 부합하는 거래처들만 DB에서 필터링하여 조회해옵니다.
     * 
     * @param searchTerm 업체명, 대표자명 또는 사업자번호 검색어 (선택)
     * @param city 주소 필터링 - 시/도 (선택)
     * @param district 주소 필터링 - 구/군 (선택)
     * @return 조건에 맞는 거래처 목록 및 결과 건수
     */
    @GetMapping("/all-partners")
    public ResponseEntity<Map<String, Object>> getAllPartnerStores(
            @RequestParam(value = "searchTerm", required = false) String searchTerm,
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "district", required = false) String district) {
        logger.info("모든 거래처 조회 요청: searchTerm={}, city={}, district={}", searchTerm, city, district);
        
        List<AccountSearchResponseDto> results = accountService.getAllPartnerStores(searchTerm, city, district);
        
        Map<String, Object> response = new HashMap<>();
        response.put("results", results);
        response.put("count", results.size());
        
        return ResponseEntity.ok(response);
    }

    /**
     * [거래처 관계 등록 API]
     * - 기능: 소상공인(BUSINESS) 매장과 도매상(PARTNER) 매장 간의 거래 연동 관계를 등록합니다.
     * - HTTP Method: POST
     * - URL: /api/account/register
     * - 데이터 송수신 흐름:
     *   1. 프론트엔드가 JSON 바디에 소상공인 매장 번호(businessSeq), 도매상 매장 번호(partnerSeq), 메모(memo)를 담아 보냅니다.
     *   2. `@RequestBody` 어노테이션에 의해 JSON이 AccountRelationRequestDto 객체로 자동 역직렬화됩니다.
     *   3. Service의 `@Transactional` 환경 하에 DAO를 호출하여 partner_relations 테이블에 행을 추가(Insert)합니다.
     *   4. 등록 성공 여부를 프론트엔드에 전달합니다.
     * 
     * @param relationDto 등록할 거래처 관계 정보 객체 (Json 바디 바인딩)
     * @return 처리 성공 여부("success" 또는 "fail")와 메시지
     */
    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> registerAccount(@RequestBody AccountRelationRequestDto relationDto) {
        logger.info("거래처 관계 등록 요청: businessSeq={}, partnerSeq={}", 
                relationDto.getBusinessSeq(), relationDto.getPartnerSeq());
        
        boolean success = accountService.registerAccount(relationDto);
        
        Map<String, Object> response = new HashMap<>();
        response.put("status", success ? "success" : "fail");
        response.put("message", success ? "거래처가 성공적으로 등록되었습니다." : "거래처 등록에 실패했습니다.");
        
        return ResponseEntity.ok(response);
    }

    /**
     * [등록된 거래처 목록 조회 API]
     * - 기능: 특정 소상공인(BUSINESS) 매장이 등록한 파트너사(거래처)들의 목록을 조회합니다. 검색 및 지역 필터가 가능합니다.
     * - HTTP Method: GET
     * - URL: /api/account/list?businessSeq=내매장번호&searchTerm=검색어&city=시&district=구
     * - 데이터 송수신 흐름:
     *   1. 내 매장의 시퀀스(businessSeq)와 필터 파라미터를 받아 DB의 partner_relations와 stores를 조인(Join) 조회합니다.
     *   2. 등록된 거래처의 상세 인적 사항 및 주소 정보를 DTO 리스트에 매핑하여 반환합니다.
     * 
     * @param businessSeq 소상공인 매장의 고유 번호 (필수)
     * @param searchTerm 검색어 (선택)
     * @param city 주소 필터 - 시/도 (선택)
     * @param district 주소 필터 - 구/군 (선택)
     * @return 내가 등록한 거래처 정보 리스트 및 결과 건수
     */
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> getRegisteredAccounts(
            @RequestParam("businessSeq") int businessSeq,
            @RequestParam(value = "searchTerm", required = false) String searchTerm,
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "district", required = false) String district) {
        logger.info("등록된 거래처 목록 조회 요청: businessSeq={}, searchTerm={}, city={}, district={}", 
                businessSeq, searchTerm, city, district);
        
        List<AccountRelationResponseDto> results = accountService.getRegisteredAccounts(businessSeq, searchTerm, city, district);
        
        Map<String, Object> response = new HashMap<>();
        response.put("results", results);
        response.put("count", results.size());
        
        return ResponseEntity.ok(response);
    }

    /**
     * [특정 거래처의 품목 목록 조회 API]
     * - 기능: 지정한 도매상(PARTNER) 매장이 보유하고 있는 취급 물품(품목) 리스트를 조회합니다.
     * - HTTP Method: GET
     * - URL: /api/account/items?partnerSeq=거래처매장번호
     * - 데이터 송수신 흐름:
     *   1. 프론트엔드에서 거래처 고유 시퀀스(partnerSeq)를 보내 발주 가능한 물품 목록을 조회 요청합니다.
     *   2. items 테이블과 categories 테이블을 조인하여 물품명, 규격, 단가, 카테고리명을 포함한 품목 리스트를 반환합니다.
     * 
     * @param partnerSeq 조회하고자 하는 파트너사(도매상) 매장의 고유 시퀀스
     * @return 해당 거래처가 제공하는 물품 리스트 및 결과 건수
     */
    @GetMapping("/items")
    public ResponseEntity<Map<String, Object>> getPartnerItems(@RequestParam("partnerSeq") int partnerSeq) {
        logger.info("거래처 품목 조회 요청: partnerSeq={}", partnerSeq);
        
        List<ItemResponseDto> results = accountService.getPartnerItems(partnerSeq);
        
        Map<String, Object> response = new HashMap<>();
        response.put("results", results);
        response.put("count", results.size());
        
        return ResponseEntity.ok(response);
    }

    /**
     * [거래처 관계 해제(삭제) API]
     * - 기능: 소상공인과 도매상 간에 등록되어 있던 연동 관계를 끊습니다 (partner_relations 테이블 행 삭제).
     * - HTTP Method: DELETE
     * - URL: /api/account/{relationSeq}
     * - 데이터 송수신 흐름:
     *   1. URL 경로에 관계 고유 번호(relationSeq)를 실어 보냅니다.
     *   2. `@PathVariable`로 추출한 번호를 이용하여 DB의 partner_relations 테이블에서 해당 레코드를 Delete 처리합니다.
     * 
     * @param relationSeq 삭제할 거래처 관계의 고유 시퀀스 (URL Path 매핑)
     * @return 삭제 결과 상태 및 응답 메시지
     */
    @DeleteMapping("/{relationSeq}")
    public ResponseEntity<Map<String, Object>> deleteAccount(@PathVariable("relationSeq") int relationSeq) {
        logger.info("거래처 관계 삭제 요청: relationSeq={}", relationSeq);
        
        boolean success = accountService.deleteAccount(relationSeq);
        
        Map<String, Object> response = new HashMap<>();
        response.put("status", success ? "success" : "fail");
        response.put("message", success ? "거래처가 성공적으로 삭제되었습니다." : "거래처 삭제에 실패했습니다.");
        
        return ResponseEntity.ok(response);
    }

    /**
     * [유저의 첫 번째 매장 시퀀스 조회 API]
     * - 기능: 로그인한 사용자가 사장님(BUSINESS)일 때, 소유한 여러 개의 매장 중 가장 먼저 생성된 첫 번째 매장의 번호(storeSeq)를 조회합니다.
     * - HTTP Method: GET
     * - URL: /api/account/first-store/{userSeq}
     * - 데이터 송수신 흐름:
     *   1. 로그인 유저 번호(userSeq)를 기반으로 stores 테이블에서 첫 매장 시퀀스를 찾아 반환합니다.
     *   2. 메인 페이지 이동 또는 디폴트 매장 데이터 로딩 시 초기값 설정에 사용됩니다.
     * 
     * @param userSeq 사용자(회원)의 고유 시퀀스
     * @return 첫 번째 매장의 storeSeq를 담은 Map 객체
     */
    @GetMapping("/first-store/{userSeq}")
    public ResponseEntity<Map<String, Object>> getFirstStoreSeq(@PathVariable("userSeq") int userSeq) {
        logger.info("첫 번째 매장 시퀀스 조회 요청: userSeq={}", userSeq);
        
        Integer storeSeq = accountService.getFirstStoreSeqByUserSeq(userSeq);
        
        Map<String, Object> response = new HashMap<>();
        response.put("storeSeq", storeSeq);
        
        return ResponseEntity.ok(response);
    }

    /**
     * [내가 등록한 거래처 간편 목록 조회 API]
     * - 기능: 특정 매장에 소속된 거래처 목록을 별도의 복잡한 가공 없이 검색 결과 포맷(AccountSearchResponseDto)으로 바로 긁어옵니다.
     * - HTTP Method: GET
     * - URL: /api/account/my-partners?storeSeq=내매장번호
     * 
     * @param storeSeq 소상공인의 현재 선택된 매장 고유 시퀀스
     * @return 등록된 파트너사 목록
     */
    @GetMapping("/my-partners")
    public ResponseEntity<List<AccountSearchResponseDto>> myPartners(
            @RequestParam Long storeSeq
    ) {
        List<AccountSearchResponseDto> list = accountService.myPartners(storeSeq);
        return ResponseEntity.ok(list);
    }
     
    /**
     * [특정 거래처 상세 정보 조회 API]
     * - 기능: 거래처의 고유 매장 시퀀스를 받아 해당 업체의 상세 프로필(대표명, 전화번호, 주소, 이메일 등)을 조회합니다.
     * - HTTP Method: GET
     * - URL: /api/account/partner/{partnerSeq}
     * 
     * @param partnerSeq 상세 조회하려는 파트너사 매장의 고유 시퀀스
     * @return 조회 성공 시 DTO 객체, 없을 시 404 Not Found 반환
     */
    @GetMapping("/partner/{partnerSeq}")
    public ResponseEntity<AccountSearchResponseDto> getPartnerDetail(@PathVariable("partnerSeq") int partnerSeq) {
        logger.info("거래처 상세 정보 조회 요청: partnerSeq={}", partnerSeq);
        
        AccountSearchResponseDto result = accountService.getPartnerDetail(partnerSeq);
        if (result == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(result);
    }
}
