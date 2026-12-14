package com.trip.planit.global.auth;

import com.trip.planit.User.apiPayload.code.status.ErrorStatus;
import com.trip.planit.User.apiPayload.exception.GeneralException;

import java.util.Objects;

/** 인증된 요청의 사용자. 소유자 확인은 {@link #checkOwner(Long)} 로 통일한다. */
public record AuthUser(Long id, String email, boolean admin) {

    public boolean isOwner(Long ownerId) {
        return ownerId != null && Objects.equals(id, ownerId);
    }

    /** 본인 리소스가 아니면 403 */
    public void checkOwner(Long ownerId) {
        if (!isOwner(ownerId)) {
            throw new GeneralException(ErrorStatus.FORBIDDEN_RESOURCE);
        }
    }
}
