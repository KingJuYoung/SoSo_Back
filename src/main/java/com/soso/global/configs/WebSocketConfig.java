package com.soso.global.configs;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * [Spring Boot STOMP 웹소켓 설정 클래스]
 * 
 * 어노테이션:
 *  - @Configuration: 스프링 빈 등록 설정을 담당하는 클래스임을 나타냅니다.
 *  - @EnableWebSocketMessageBroker: HTML5 웹소켓을 기반으로 하되, 보다 추상화되고 유연한 '메시지 브로커(STOMP)'를 활성화합니다.
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    /**
     * [메시지 브로커 채널 설정]
     * - config.enableSimpleBroker("/sub"):
     *   프론트엔드가 특정 채널을 '구독(Subscribe)'하여 실시간 데이터를 비동기로 전송받을 수 있도록 브로커 채널 주소 접두사를 "/sub"로 지정합니다.
     * - config.setApplicationDestinationPrefixes("/pub"):
     *   프론트엔드에서 서버로 메시지를 보낼 때(Publish) 요청 주소의 접두사를 "/pub"로 매핑합니다.
     *   (예: /pub/chat/message 형태로 요청이 오면 @MessageMapping으로 연동됨)
     */
    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        // 프론트가 실시간 수신 구독하는 주소
        config.enableSimpleBroker("/sub");

        // 프론트가 서버로 실시간 메시지 송신 시 사용하는 주소
        config.setApplicationDestinationPrefixes("/pub");
    }

    /**
     * [STOMP 웹소켓 엔드포인트 등록]
     * - registry.addEndpoint("/ws"):
     *   최초 웹소켓 커넥션을 맺기 위한 핸드셰이크 URL을 "/ws" 로 설정합니다.
     * - setAllowedOriginPatterns:
     *   CORS(Cross-Origin Resource Sharing) 문제를 방지하기 위해 프론트 개발 환경 및 실 서버 호스트 도메인의 접속 권한을 명시적으로 허용합니다.
     * - withSockJS():
     *   HTML5 웹소켓을 지원하지 않는 구형 웹 브라우저(예: 구형 IE 등) 환경에서도 폴백(Fallback) 기술을 이용해 연결을 계속 유지할 수 있게 SockJS 호환 라이브러리를 가동합니다.
     */
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("http://localhost:5173", "https://emsemsdl.shop", "https://soso-test-1dd3d.web.app")
                .withSockJS();
    }
}
