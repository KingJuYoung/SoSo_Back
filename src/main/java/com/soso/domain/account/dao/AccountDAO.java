package com.soso.domain.account.dao;

import com.soso.domain.account.dto.AccountRelationRequestDto;
import com.soso.domain.account.dto.AccountRelationResponseDto;
import com.soso.domain.account.dto.AccountSearchResponseDto;
import com.soso.domain.account.dto.ItemResponseDto;
import com.soso.domain.account.dto.PartnerDetailDto;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

/**
 * @file AccountDAO.java
 * @description 거래처 관련 DB 접근을 담당하는 DAO 클래스입니다.
 */
@Repository
public class AccountDAO {

    @Autowired
    private SqlSessionTemplate mybatis;

    private static final String NAMESPACE = "com.soso.domain.account.dao.AccountDAO";

    /**
     * [업체명 또는 사업자 번호로 거래처 검색]
     * - 호출 쿼리 ID: com.soso.domain.account.dao.AccountDAO.searchPartnerStores
     * - 전달 매개변수: searchTerm (String)
     * - 반환 데이터: 검색 매치된 DTO 리스트
     */
    public List<AccountSearchResponseDto> searchPartnerStores(String searchTerm) {
        return mybatis.selectList(NAMESPACE + ".searchPartnerStores", searchTerm);
    }

    /**
     * [모든 거래처 매장 조회 (검색 및 지역 필터 적용)]
     * - 호출 쿼리 ID: com.soso.domain.account.dao.AccountDAO.getAllPartnerStores
     * - 전달 매개변수: Map (searchTerm, city, district)
     * - 설명: MyBatis의 동적 쿼리 구문에서 활용할 수 있도록 파라미터를 Map 구조에 바인딩하여 SQL 세션에 넘깁니다.
     */
    public List<AccountSearchResponseDto> getAllPartnerStores(String searchTerm, String city, String district) {
        java.util.Map<String, Object> params = new java.util.HashMap<>();
        params.put("searchTerm", searchTerm);
        params.put("city", city);
        params.put("district", district);
        return mybatis.selectList(NAMESPACE + ".getAllPartnerStores", params);
    }

    /**
     * [거래처 관계 등록]
     * - 호출 쿼리 ID: com.soso.domain.account.dao.AccountDAO.insertPartnerRelation
     * - 전달 매개변수: AccountRelationRequestDto 객체
     * - 반환 데이터: Insert된 행의 수 (성공 시 1)
     */
    public int insertPartnerRelation(AccountRelationRequestDto relationDto) {
        return mybatis.insert(NAMESPACE + ".insertPartnerRelation", relationDto);
    }

    /**
     * [특정 사업장(소상공인)의 등록된 거래처 목록 조회 (필터 포함)]
     * - 호출 쿼리 ID: com.soso.domain.account.dao.AccountDAO.getPartnerRelationsByBusinessSeq
     * - 전달 매개변수: Map (businessSeq, searchTerm, city, district)
     * - 설명: 특정 소상공인(businessSeq)이 등록한 partner_relations 테이블의 관계들과 매칭되는 stores 테이블 상세 정보를 Join하여 가져옵니다.
     */
    public List<AccountRelationResponseDto> getPartnerRelationsByBusinessSeq(int businessSeq, String searchTerm, String city, String district) {
        java.util.Map<String, Object> params = new java.util.HashMap<>();
        params.put("businessSeq", businessSeq);
        params.put("searchTerm", searchTerm);
        params.put("city", city);
        params.put("district", district);
        return mybatis.selectList(NAMESPACE + ".getPartnerRelationsByBusinessSeq", params);
    }

    /**
     * [특정 거래처가 관리하는 품목(취급 물품) 목록 조회]
     * - 호출 쿼리 ID: com.soso.domain.account.dao.AccountDAO.getItemsByPartnerSeq
     * - 전달 매개변수: partnerSeq (int)
     */
    public List<ItemResponseDto> getItemsByPartnerSeq(int partnerSeq) {
        return mybatis.selectList(NAMESPACE + ".getItemsByPartnerSeq", partnerSeq);
    }

    /**
     * [거래처 관계 연동 해제(삭제)]
     * - 호출 쿼리 ID: com.soso.domain.account.dao.AccountDAO.deletePartnerRelation
     * - 전달 매개변수: relationSeq (int)
     * - 반환 데이터: 삭제된 행의 수
     */
    public int deletePartnerRelation(int relationSeq) {
        return mybatis.delete(NAMESPACE + ".deletePartnerRelation", relationSeq);
    }

    /**
     * [유저 소유의 최초 매장 번호 조회]
     * - 호출 쿼리 ID: com.soso.domain.account.dao.AccountDAO.getFirstStoreSeqByUserSeq
     * - 전달 매개변수: userSeq (int)
     * - 반환 데이터: 가장 낮은 store_seq 단일 건
     */
    public Integer getFirstStoreSeqByUserSeq(int userSeq) {
        return mybatis.selectOne(NAMESPACE + ".getFirstStoreSeqByUserSeq", userSeq);
    }

    /**
     * [내가 등록한 거래처 목록 조회]
     * - 호출 쿼리 ID: com.soso.domain.account.dao.AccountDAO.myPartners
     * - 전달 매개변수: storeSeq (Long)
     */
    public List<AccountSearchResponseDto> myPartners(Long storeSeq) {
        return mybatis.selectList(NAMESPACE + ".myPartners", storeSeq);
    }

    /**
     * [특정 거래처(파트너사) 상세 정보 조회]
     * - 호출 쿼리 ID: com.soso.domain.account.dao.AccountDAO.getPartnerDetail
     * - 전달 매개변수: partnerSeq (int)
     * - 반환 데이터: 단일 DTO 객체 (selectOne 사용)
     */
    public AccountSearchResponseDto getPartnerDetail(int partnerSeq) {
        return mybatis.selectOne(NAMESPACE + ".getPartnerDetail", partnerSeq);
    }
}
