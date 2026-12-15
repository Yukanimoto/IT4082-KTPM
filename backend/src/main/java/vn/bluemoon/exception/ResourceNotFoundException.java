package vn.bluemoon.exception;

// loi khong tim thay du lieu
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}