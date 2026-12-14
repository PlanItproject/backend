package com.trip.planit.global.auth;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 컨트롤러 파라미터에 로그인 사용자({@link AuthUser})를 주입한다.
 * 기존에는 컨트롤러마다 @AuthenticationPrincipal User / expression="name" / Principal / getAuthenticatedUserId()
 * 4가지 방식이 섞여 있었고, 그중 2가지는 타입 불일치로 항상 null 이거나 예외가 났다.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface LoginUser {
}
