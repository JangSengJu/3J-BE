package com.jjj.jjj.domain.ai.client;

//Groq API 통신 과정에서 발생하는 예외를 나타내는 사용자 정의 예외 클래스
public class GroqException extends RuntimeException {

    //오류 메시지를 전달받아 예외 객체를 생성
    //@param message 예외가 발생한 이유를 설명하는 메시지
    public GroqException(String message) {
        // 부모 클래스인 RuntimeException에 오류 메시지 전달
        super(message);
    }

    //오류 메시지와 원인이 된 예외를 함께 전달받아 예외 객체를 생성
    public GroqException(String message, Throwable cause) {
        // 부모 클래스에 오류 메시지와 원본 예외를 전달
        super(message, cause);
    }
}
