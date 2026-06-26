package com.soso.domain.mypage.controllers;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.soso.domain.mypage.dto.BusinessMultiProfileDTO;
import com.soso.domain.mypage.dto.BusinessMypageDTO;
import com.soso.domain.mypage.dto.BusinessUpdateDTO;
import com.soso.domain.mypage.dto.BusinessNotificationSettingsDTO;
import com.soso.domain.mypage.services.BusinessMypageService;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;

import tools.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/api/member/business")
public class BusinessMypageController {

    @Autowired
    private BusinessMypageService businessMypageService;

    @GetMapping("/profile")
    public ResponseEntity<BusinessMypageDTO> getBusinessProfile(
            @RequestAttribute("user_seq") Long user_seq,
            @org.springframework.web.bind.annotation.RequestParam(required = false) Long storeSeq) {
        
        // 특정 매장 번호(storeSeq)가 넘어오면 해당 매장 정보를, 없으면 기본 정보를 조회합니다.
        BusinessMypageDTO profile = businessMypageService.getBusinessMypage(user_seq, storeSeq);
        
        if (profile == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(profile);
    }

    /**
     * 🏪 사장님이 등록한 모든 매장 목록 조회 API
     * 헤더의 프로필 스위처(Profile Switcher) 등에 사용됩니다.
     */
    @GetMapping("/stores")
    public ResponseEntity<java.util.List<BusinessMypageDTO>> getAllStores(@RequestAttribute("user_seq") Long user_seq) {
        java.util.List<BusinessMypageDTO> stores = businessMypageService.getAllStores(user_seq);
        return ResponseEntity.ok(stores);
    }

    @PutMapping("/update")
    public ResponseEntity<Map<String, String>> updateBusinessProfile(
            @RequestAttribute("user_seq") Long userSeq,
            @ModelAttribute BusinessUpdateDTO updateDto) {

        Map<String, String> response = new HashMap<>();
        try {
            updateDto.setUserSeq(userSeq);
            System.out.println("컨트롤러 DTO : " + updateDto.getNickname() + " : " + updateDto.getEmail() + " : " + updateDto.getAddress1());
            String result = businessMypageService.updateBusinessProfile(updateDto);

            if ("duplNickname".equals(result)) {
                response.put("status", "duplNickname");
                response.put("message", "이미 사용 중인 닉네임입니다. 다시 입력해주세요");
            } else if ("duplEmail".equals(result)) {
                response.put("status", "duplEmail");
                response.put("message", "이미 사용 중인 이메일입니다. 다시 입력해주세요");
            } else if ("success".equals(result)) {
                response.put("status", "success");
                response.put("message", "업체 정보 수정이 완료되었습니다.");
            }
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("status", "error");
            response.put("message", "수정 중 오류가 발생했습니다: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * [다중 매장(멀티 프로필) 신규 등록 API]
     * - HTTP Method: POST
     * - URL: /api/member/business/multiprofile/register
     * - 데이터 송수신 방식:
     *   프론트엔드에서 상호명, 주소 등 텍스트 데이터를 JSON 문자열 형태인 'registerData' 파트로 보내고,
     *   매장 내부/외부 사진 파일들을 각각 'exteriorImg', 'interiorImg' 바이너리 파트로 담아
     *   multipart/form-data 인코딩 타입으로 보냅니다.
     * 
     * @param userSeq - 인터셉터/필터 단계에서 토큰 검증 후 추출하여 HttpServletRequest에 저장된 사장님 고유 번호
     * @param registerData - JSON 구조의 신규 매장 기본 정보 텍스트 (상호명, 개업일자, 대표명 등)
     * @param exteriorImg - 가게 외부 사진 (MultipartFile)
     * @param interiorImg - 가게 내부 사진 (MultipartFile)
     * @return 성공 여부에 따른 응답 맵({ status: "success/error", message: "설명" })
     */
    @PostMapping("/multiprofile/register")
    public ResponseEntity<Map<String, String>> registerMultiProfile(
            @RequestAttribute("user_seq") Long userSeq,
            @RequestPart("registerData") String registerData,
            @RequestPart(value = "exteriorImg", required = false) MultipartFile exteriorImg,
            @RequestPart(value = "interiorImg", required = false) MultipartFile interiorImg) {

        Map<String, String> response = new HashMap<>();
        try {
            // 1. [JSON 역직렬화 처리]
            // - @RequestPart의 registerData 스트링을 Jackson ObjectMapper를 사용하여 
            //   DTO 객체(BusinessMultiProfileDTO) 형태로 자바 메모리에 바인딩합니다.
            ObjectMapper objectMapper = new ObjectMapper();
            BusinessMultiProfileDTO registerDto = objectMapper.readValue(registerData, BusinessMultiProfileDTO.class);
            
            // 2. 현재 로그인 중인 사장님 유저의 고유 시퀀스 저장
            registerDto.setUserSeq(userSeq);

            // 3. 비즈니스 로직(사업자 인증 검증, DB 인서트, GCS 이미지 업로드)을 처리하기 위해 서비스 호출
            String result = businessMypageService.registerMultiProfile(registerDto, exteriorImg, interiorImg);

            // 4. 서비스 반환 값에 따른 대응 응답 데이터 작성
            if ("success".equals(result)) {
                response.put("status", "success");
                response.put("message", "새로운 매장이 성공적으로 등록되었습니다.");
            } else if ("invalidBizInfo".equals(result)) {
                response.put("status", "error");
                response.put("message", "사업자 정보가 유효하지 않거나 이미 등록된 번호입니다.");
            } else {
                response.put("status", "error");
                response.put("message", "매장 등록에 실패했습니다.");
            }
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("status", "error");
            response.put("message", "등록 중 오류가 발생했습니다: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * 스마트 알림 설정 조회 API
     * GET /api/member/business/notification-settings
     */
    @GetMapping("/notification-settings")
    public ResponseEntity<BusinessNotificationSettingsDTO> getNotificationSettings(
            @RequestAttribute("user_seq") Long userSeq,
            @RequestParam Long storeSeq) {
        
        BusinessNotificationSettingsDTO settings = businessMypageService.getNotificationSettings(userSeq, storeSeq);
        return ResponseEntity.ok(settings);
    }

    /**
     * 스마트 알림 설정 저장 API
     * PUT /api/member/business/notification-settings
     */
    @PutMapping("/notification-settings")
    public ResponseEntity<Map<String, String>> updateNotificationSettings(
            @RequestAttribute("user_seq") Long userSeq,
            @RequestParam Long storeSeq,
            @RequestBody BusinessNotificationSettingsDTO settingsDto) {
        
        Map<String, String> response = new HashMap<>();
        try {
            businessMypageService.updateNotificationSettings(userSeq, storeSeq, settingsDto);
            response.put("status", "success");
            response.put("message", "알림 설정이 성공적으로 저장되었습니다.");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            e.printStackTrace();
            response.put("status", "error");
            response.put("message", "알림 설정 저장 중 오류가 발생했습니다: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
}
