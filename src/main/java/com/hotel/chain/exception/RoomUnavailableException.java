package com.hotel.chain.exception;

/**
 * Ngoại lệ ném ra khi hạng phòng không còn đủ phòng vật lý trống để giữ chỗ hoặc đặt phòng.
 */
public class RoomUnavailableException extends RuntimeException {
    public RoomUnavailableException(String message) {
        super(message);
    }
}
