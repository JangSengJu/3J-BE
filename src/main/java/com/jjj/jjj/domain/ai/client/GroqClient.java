package com.jjj.jjj.domain.ai.client;

import java.util.function.Consumer;

//Groq API 클라이언트가 제공해야 하는 기능을 정의하는 인터페이스
//실제 HTTP 통신 및 응답 처리는 이를 구현하는 클래스에서 담당
public interface GroqClient {

    //Groq API를 사용할 수 있는 상태인지 확인한다. 일반적으로 API Key가 설정되어 있는지 검사
    // @return API 사용 가능 여부
    boolean isAvailable();

    //현재 클라이언트가 사용하도록 설정된 AI 모델 이름을 반환한다. @return 모델 이름
    String model();

    // 시스템 지침과 사용자 프롬프트를 전달하여 Groq API로부터 일반 JSON 형식의 응답을 생성
    String generateJson(String systemInstruction, String userPrompt) throws Exception;

    //시스템 지침과 사용자 프롬프트를 전달하여 Groq API로부터 Markdown 스트리밍 응답을 수신
    void streamMarkdown(String systemInstruction, String userPrompt, Consumer<String> onDelta) throws Exception;
}
