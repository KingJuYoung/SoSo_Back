package com.soso.domain.notification.services;

import com.soso.domain.notification.dao.NotificationDAO;
import com.soso.domain.notification.dto.NotificationDTO;
import com.soso.domain.notification.events.NotificationEvent;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * [초보자 가이드 - 알림 서비스 클래스]
 * 
 * 개념: Service는 애플리케이션의 핵심 '비즈니스 로직'이 흐르는 공간입니다. 
 *      DAO를 호출하여 DB를 조작하고, 웹소켓을 보내는 등의 조율 역할을 수행합니다.
 * 어노테이션 설명:
 *  - @Service: 이 클래스가 비즈니스 로직을 처리하는 스프링 서비스 컴포넌트임을 명시하여 스프링 컨테이너가 관리하게 합니다.
 */
@Service
public class NotificationService {

    // DB 접근 객체 주입
    @Autowired
    private NotificationDAO notificationDAO;

    // 스프링 STOMP 웹소켓의 메시지 전송 템플릿 주입 (지정 주소로 실시간 알림을 보낼 때 사용)
    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    /**
     * [테이블 자동 초기화 메소드]
     * 어노테이션 설명:
     *  - @PostConstruct: 스프링 빈(Bean) 객체가 완전히 생성되고 의존성 주입이 완료된 후 최초 1회 자동으로 실행되는 안성맞춤 어노테이션입니다.
     * 기능: 애플리케이션 시작 시 notifications 테이블이 혹시나 데이터베이스에 존재하지 않으면 자동으로 새롭게 생성해줍니다.
     */
    @PostConstruct
    public void init() {
        try {
            notificationDAO.createTableIfNotExists();
        } catch (Exception e) {
            System.err.println("[NotificationService] 테이블 초기화 실패: " + e.getMessage());
        }
    }

    /**
     * [알림 이벤트 리스너]
     * 
     * 어노테이션 설명:
     *  - @Async:
     *    사용자가 재고를 차감하거나 발주를 넣는 등 주 쓰레드(Main Thread)에서 일어난 연산이
     *    알림 저장/발송 작업으로 인해 지연(Block)되는 것을 방지합니다.
     *    독립된 비동기 백그라운드 쓰레드 풀에서 안전하게 비동기 가동됩니다.
     *  - @EventListener:
     *    어플리케이션 전역에서 `publisher.publishEvent(new NotificationEvent(...))` 형태로 
     *    발행된 이벤트를 감지하여 본 메소드를 호출시킵니다.
     *  - @Transactional(propagation = Propagation.REQUIRES_NEW):
     *    기존에 실행되던 트랜잭션(예: 재고 차감 비즈니스 트랜잭션)과 별개로
     *    알림에 대한 DB 저장을 독자적인 새 트랜잭션으로 격리 및 보장하여
     *    알림 등록에 실패하더라도 원본 발주/재고 트랜잭션이 롤백되지 않게 분리합니다.
     */
    @Async
    @EventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleNotificationEvent(NotificationEvent event) {
        // 1. 알림 유형 매핑 및 수신 동의 여부 체크
        //    (DB에 저장된 사용자의 매장 알림 설정에 동의(Y)했는지 체크)
        String configType = mapEventToConfigType(event.getType());
        String isEnabled = notificationDAO.checkNotificationEnabled(event.getStoreSeq(), configType);
        
        // 사용자가 해당 종류의 알림 수신을 비활성화(N) 해 두었다면 작업을 패스함
        if ("N".equals(isEnabled)) {
            System.out.println("[NotificationService] 알림 발송 생략 (수신 비동의): " + event.getTitle());
            return;
        }

        // 2. 이벤트 객체로부터 데이터 전달받아 저장용 DTO 바구니 조립
        NotificationDTO notification = new NotificationDTO(
            event.getStoreSeq(),
            event.getType(),
            event.getTitle(),
            event.getMessage()
        );
        notification.setCreatedAt(LocalDateTime.now());
        notification.setIsRead("N"); // 기본 안읽음으로 설정

        // 3. 알림 내역을 DB 테이블(notifications)에 안전하게 인서트 저장
        notificationDAO.insertNotification(notification);

        // 4. 실시간 웹소켓(STOMP Broker)을 통한 화면 전송
        // - 대상 토픽: /sub/store/{storeSeq}/notifications
        // - 전송 방식: SimpMessagingTemplate의 convertAndSend를 사용해
        //             스프링에 등록된 간단한 인메모리 브로커 채널로 JSON 포맷팅하여 메시지를 발행(Publish)합니다.
        //             이를 해당 토픽을 웹소켓으로 구독하고 있던 React 프론트엔드가 감지해 수신하게 됩니다.
        String destination = "/sub/store/" + event.getStoreSeq() + "/notifications";
        messagingTemplate.convertAndSend(destination, notification);
    }

    /**
     * 비즈니스 알림 코드를 알림 설정 카테고리 대분류 코드로 맵핑합니다.
     */
    private String mapEventToConfigType(String eventType) {
        if (eventType == null) return "COMMON";
        switch (eventType) {
            case "SAFETY_LACK":
            case "STOCK_LACK":
            case "STOCK":
                return "STOCK_SHORTAGE";
            case "EXPIRY":
            case "EXPIRY_LACK":
                return "EXPIRY_IMMINENT";
            case "ORDER":
            case "ORDER_STATUS":
                return "ORDER_STATUS";
            case "CHAT":
                return "CHAT";
            case "MARKETING":
                return "MARKETING";
            case "NIGHT":
                return "NIGHT_RESTRICTION";
            default:
                return "COMMON";
        }
    }

    /**
     * [최근 3일간의 알림 목록 가져오기]
     */
    public List<NotificationDTO> getRecentNotifications(int storeSeq) {
        return notificationDAO.selectRecentNotifications(storeSeq);
    }

    /**
     * [특정 알림 읽음 표시]
     */
    @Transactional
    public void markAsRead(int notificationSeq) {
        notificationDAO.updateNotificationRead(notificationSeq);
    }
}
