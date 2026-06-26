package com.soso.domain.account.services;

import com.soso.domain.account.dao.AccountDAO;
import com.soso.domain.account.dto.AccountRelationRequestDto;
import com.soso.domain.account.dto.AccountRelationResponseDto;
import com.soso.domain.account.dto.AccountSearchResponseDto;
import com.soso.domain.account.dto.ItemResponseDto;
import com.soso.domain.account.dto.PartnerDetailDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @file AccountService.java
 * @description 거래처 관련 비즈니스 로직을 처리하는 서비스 클래스입니다.
 */
@Service
public class AccountService {

    @Autowired
    private AccountDAO accountDAO;

    /**
     * [파트너사(거래처) 검색]
     * - 역할: 업체명 또는 사업자 번호 조건에 일치하는 도매상 매장들을 조회합니다.
     * - 데이터 흐름: Controller -> DAO의 searchPartnerStores() -> MyBatis Mapper
     */
    public List<AccountSearchResponseDto> searchAccounts(String searchTerm) {
        return accountDAO.searchPartnerStores(searchTerm);
    }

    /**
     * [모든 파트너사(거래처) 조회]
     * - 역할: 시스템 내부의 전체 파트너사 정보를 필터(검색어, 시/도, 구/군)를 적용하여 조회합니다.
     * - 데이터 흐름: 필터 조건들을 Map으로 담지 않고, DAO에 각각의 파라미터로 매칭하여 전달합니다.
     */
    public List<AccountSearchResponseDto> getAllPartnerStores(String searchTerm, String city, String district) {
        return accountDAO.getAllPartnerStores(searchTerm, city, district);
    }

    /**
     * [거래처 관계 등록]
     * - 역할: 소상공인 매장과 도매상 매장 간의 비즈니스 연결 고리를 저장합니다.
     * - 트랜잭션 관리: `@Transactional`을 통해 DB insert가 성공적으로 완료되어 데이터 정합성이 보장되도록 합니다.
     * - 데이터 흐름: 반환된 영향받은 행 수가 1 이상(즉, 등록 성공)이면 true를 리턴합니다.
     */
    @Transactional
    public boolean registerAccount(AccountRelationRequestDto relationDto) {
        return accountDAO.insertPartnerRelation(relationDto) > 0;
    }

    /**
     * [등록된 거래처 목록 조회]
     * - 역할: 소상공인이 본인 매장(businessSeq)에 등록해 둔 연동 거래처 목록을 조건 필터를 포함해 조회해옵니다.
     */
    public List<AccountRelationResponseDto> getRegisteredAccounts(int businessSeq, String searchTerm, String city, String district) {
        return accountDAO.getPartnerRelationsByBusinessSeq(businessSeq, searchTerm, city, district);
    }

    /**
     * [거래처별 품목 목록 조회]
     * - 역할: 발주서 작성 등을 위해 특정 거래처(파트너사)가 관리하고 판매하는 품목 리스트를 가져옵니다.
     */
    public List<ItemResponseDto> getPartnerItems(int partnerSeq) {
        return accountDAO.getItemsByPartnerSeq(partnerSeq);
    }

    /**
     * [거래처 관계 삭제]
     * - 역할: 소상공인과 파트너사 간의 연동 관계(partner_relations)를 DB에서 삭제 처리합니다.
     * - 트랜잭션 관리: 데이터 삭제 연산 실패 시 롤백하기 위해 `@Transactional`을 적용합니다.
     */
    @Transactional
    public boolean deleteAccount(int relationSeq) {
        return accountDAO.deletePartnerRelation(relationSeq) > 0;
    }

    /**
     * [유저의 첫 번째 매장 시퀀스 조회]
     * - 역할: 로그인한 사장님 유저에게 할당된 여러 매장 목록 중 첫 번째 매장(가장 생성일이 오래된 매장)의 고유 번호를 받아옵니다.
     */
    public Integer getFirstStoreSeqByUserSeq(int userSeq) {
        return accountDAO.getFirstStoreSeqByUserSeq(userSeq);
    }

    /**
     * [내가 등록한 거래처 목록 조회 (간편 포맷)]
     * - 역할: 특정 storeSeq(소상공인)가 발주 상대로 등록해 둔 파트너사 목록을 조회합니다.
     */
    public List<AccountSearchResponseDto> myPartners(Long storeSeq) {
        return accountDAO.myPartners(storeSeq);
    }

    /**
     * [특정 거래처(파트너사) 상세 정보 조회]
     * - 역할: 파트너사 매장의 기본정보뿐 아니라 소속 사장님의 연락처, 이메일까지 포함한 상세 정보를 조회합니다.
     */
    public AccountSearchResponseDto getPartnerDetail(int partnerSeq) {
        return accountDAO.getPartnerDetail(partnerSeq);
    }
}
