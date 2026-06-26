package com.soso.domain.mypage.services;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.soso.domain.file.dao.FileDAO;
import com.soso.domain.file.dto.FileSaveDto;
import com.soso.domain.file.services.FileService;
import com.soso.domain.member.dao.MemberDAO;
import com.soso.domain.member.services.BizValidationService;
import com.soso.domain.mypage.dao.BusinessMypageDAO;
import com.soso.domain.mypage.dto.BusinessMultiProfileDTO;
import com.soso.domain.mypage.dto.BusinessMypageDTO;
import com.soso.domain.mypage.dto.BusinessUpdateDTO;
import com.soso.domain.mypage.dto.BusinessNotificationSettingsDTO;
import com.soso.domain.mypage.dto.UserNotificationSettingDTO;
import java.util.HashMap;
import java.util.Map;

@Service
public class BusinessMypageService {

    @Autowired
    private BusinessMypageDAO businessMypageDAO;

    @Autowired
    private MemberDAO memberDAO;

    @Autowired
    private FileService fileService;

    @Autowired
    private FileDAO fileDAO;

    @Autowired
    private BizValidationService bizValidationService; // 사업자 인증 서비스 주입

    /**
     * 👤 사장님 마이페이지 정보 조회
     * 특정 매장(storeSeq) 정보와 함께 사장님의 계정 정보를 가져옵니다.
     * storeSeq가 null이면 기본 매장(첫 번째)을 가져옵니다.
     */
    public BusinessMypageDTO getBusinessMypage(Long user_Seq, Long storeSeq) {
        BusinessMypageDTO dto = businessMypageDAO.getBusinessInfo(user_Seq, storeSeq);
        
        if (dto != null && dto.getProfileImageUrl() != null && !dto.getProfileImageUrl().isEmpty()) {
            // DB에 저장된 sysname 목록을 풀 URL 형태로 변환하지 않고 그대로 넘깁니다. 
            // 프론트엔드에서 split(',') 하여 처리하기 때문입니다.
        }
        
        return dto;
    }

    /**
     * 🏪 사장님이 소유한 모든 매장 목록 조회
     */
    public List<BusinessMypageDTO> getAllStores(Long userSeq) {
        return businessMypageDAO.getAllStores(userSeq);
    }

    @Transactional(rollbackFor = Exception.class)
    public String updateBusinessProfile(BusinessUpdateDTO updateDto) throws Exception {
        Long userSeq = updateDto.getUserSeq();
        Long storeSeq = updateDto.getStoreSeq(); // 🏪 [멀티 프로필] 수정 대상 매장 번호

        // 1. 닉네임 중복 체크 (본인 제외)
        if (memberDAO.countByNicknameExcludingSelf(updateDto.getNickname(), userSeq.intValue()) > 0) {
            return "duplNickname";
        }

        // 2. 이메일 중복 체크 (본인 제외)
        if (memberDAO.countByEmailExcludingSelf(updateDto.getEmail(), userSeq.intValue()) > 0) {
            return "duplEmail";
        }

        // 3. 사용자 및 상점 정보 업데이트
        businessMypageDAO.updateUser(updateDto);
        businessMypageDAO.updateStore(updateDto); // Mapper에서 storeSeq 조건으로 특정 매장만 수정함

        // 4. [멀티 프로필 대응] 해당 매장(storeSeq)의 기존 이미지 목록만 조회
        // board_seq에 storeSeq를 넣어 어떤 매장의 사진을 바꿀지 명확히 함
        List<FileSaveDto> existingFiles = fileDAO.getFilesByBoardSeqAndCategory(storeSeq.intValue(), "STORE_IMAGE");

        // 5. 외관 사진 처리 (Index 0)
        MultipartFile exteriorImg = updateDto.getExteriorImg();
        if (exteriorImg != null && !exteriorImg.isEmpty()) {
            String oldSysName = (existingFiles.size() > 0) ? existingFiles.get(0).getSysname() : null;
            // updateFile 대신 uploadToGcsAndGetUrlWithBoardSeq 등을 사용하여 storeSeq와 함께 저장하는 로직 권장
            // 여기서는 기존 아키텍처를 유지하며 oldSysName을 교체함
            fileService.updateFileWithBoardSeq(exteriorImg, userSeq.intValue(), "STORE_IMAGE", oldSysName, storeSeq.intValue());
        }

        // 6. 내부 사진 처리 (Index 1)
        MultipartFile interiorImg = updateDto.getInteriorImg();
        if (interiorImg != null && !interiorImg.isEmpty()) {
            String oldSysName = (existingFiles.size() > 1) ? existingFiles.get(1).getSysname() : null;
            fileService.updateFileWithBoardSeq(interiorImg, userSeq.intValue(), "STORE_IMAGE", oldSysName, storeSeq.intValue());
        }

        return "success";
    }

    /**
     * 다중 매장 등록 비즈니스 로직
     * DB에 매장 정보를 저장하고, 업로드된 사진 파일들을 처리합니다.
     * 
     * @param registerDto - 매장 정보 데이터 가방
     * @param exteriorImg - 외부 사진 파일
     * @param interiorImg - 내부 사진 파일
     * @return 성공 시 "success", 실패 시 "fail"
     * @throws Exception - DB 저장 또는 파일 업로드 중 발생할 수 있는 예외
     */
    @Transactional(rollbackFor = Exception.class)
    public String registerMultiProfile(BusinessMultiProfileDTO registerDto, MultipartFile exteriorImg, MultipartFile interiorImg) throws Exception {
        
        // 1. [사업자 번호 진위인증 검사] 
        // 국세청 진위 확인 서비스를 연동하여 대표명, 상호명, 개업일, 등록번호 진위를 조회합니다.
        // 다중 매장 등록(멀티 프로필)이므로 기존 회원 여부 중복 검사 로직을 우회하여 통과 가능케 설정합니다.
        boolean isValid = bizValidationService.validateBusiness(registerDto);
        
        if (!isValid) {
            // 정보 불일치 시
            return "invalidBizInfo";
        }

        // 2. [신규 매장 테이블 insert]
        // MyBatis의 useGeneratedKeys 설정을 활용해 신규 insert 후 자동 할당된 storeSeq PK 키값을 자바 객체에 돌려받습니다.
        int result = businessMypageDAO.insertStore(registerDto);

        if (result > 0) {
            // DB에 등록되어 생성된 새 매장 번호를 획득합니다.
            Long storeSeq = registerDto.getStoreSeq();
            Integer userSeq = registerDto.getUserSeq().intValue();

            // 3. [가게 외관 파일 GCS 업로드 및 DB 메타데이터 저장]
            if (exteriorImg != null && !exteriorImg.isEmpty()) {
                fileService.uploadToGcsAndGetUrlWithBoardSeq(exteriorImg, userSeq, "STORE_IMAGE", storeSeq.intValue());
            }

            // 4. [가게 내부 파일 GCS 업로드 및 DB 메타데이터 저장]
            if (interiorImg != null && !interiorImg.isEmpty()) {
                fileService.uploadToGcsAndGetUrlWithBoardSeq(interiorImg, userSeq, "STORE_IMAGE", storeSeq.intValue());
            }

            return "success";
        }
        
        // 데이터 인서트 실패 시
        return "fail";
    }

    /**
     * 스마트 알림 설정 조회
     */
    public BusinessNotificationSettingsDTO getNotificationSettings(Long userSeq, Long storeSeq) {
        BusinessMypageDTO profile = businessMypageDAO.getBusinessInfo(userSeq, storeSeq);
        String alertStockYn = "N";
        String alertExpiryYn = "N";
        String alertOrderYn = "N";
        
        if (profile != null) {
            alertStockYn = profile.getAlertStockYn() != null ? profile.getAlertStockYn() : "N";
            alertExpiryYn = profile.getAlertExpiryYn() != null ? profile.getAlertExpiryYn() : "N";
            alertOrderYn = profile.getAlertOrderYn() != null ? profile.getAlertOrderYn() : "N";
        }
        
        List<UserNotificationSettingDTO> settings = businessMypageDAO.getUserNotificationSettings(storeSeq);
        return new BusinessNotificationSettingsDTO(alertStockYn, alertExpiryYn, alertOrderYn, settings);
    }

    /**
     * 스마트 알림 설정 저장 (트랜잭션 적용)
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateNotificationSettings(Long userSeq, Long storeSeq, BusinessNotificationSettingsDTO settingsDto) throws Exception {
        // 1. users 테이블의 전역 알림 설정 업데이트
        Map<String, Object> userParams = new HashMap<>();
        userParams.put("userSeq", userSeq);
        userParams.put("alertStockYn", settingsDto.getAlertStockYn());
        userParams.put("alertExpiryYn", settingsDto.getAlertExpiryYn());
        userParams.put("alertOrderYn", settingsDto.getAlertOrderYn());
        businessMypageDAO.updateUserAlertSettings(userParams);

        // 2. user_notification_settings 매장 상세 알림 설정 업데이트 (기존 설정 DELETE 후 INSERT)
        businessMypageDAO.deleteUserNotificationSettings(storeSeq);
        
        if (settingsDto.getSettings() != null) {
            for (UserNotificationSettingDTO setting : settingsDto.getSettings()) {
                setting.setStoreSeq(storeSeq);
                businessMypageDAO.insertUserNotificationSetting(setting);
            }
        }
    }
}
