// 원본: src/main/java/kr/allcll/backend/support/exception/AllcllErrorCode.java 중 로그인 관련 코드만 발췌

    SEJONG_LOGIN_FAIL(HttpStatus.UNAUTHORIZED, "학번 또는 비밀번호가 올바르지 않습니다."),
    SEJONG_PRIVACY_CONSENT_REQUIRED(HttpStatus.UNAUTHORIZED, "세종대 포털에서 개인정보 수집동의를 먼저 완료해주세요."),
    SEJONG_ACCOUNT_LOCKED(HttpStatus.UNAUTHORIZED, "계정이 잠겨 있습니다. 세종대 포털에서 계정 잠금을 해제해주세요."),
    SEJONG_PASSWORD_CHANGE_REQUIRED(HttpStatus.UNAUTHORIZED, "비밀번호 변경이 필요합니다. 세종대 포털에서 비밀번호를 변경해주세요."),
    SEJONG_LOGIN_IO_ERROR(HttpStatus.BAD_GATEWAY, "세종포털 로그인 서버와 통신 중 오류가 발생했습니다."),
