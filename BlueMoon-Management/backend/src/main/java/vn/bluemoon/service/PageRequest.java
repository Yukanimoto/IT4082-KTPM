package vn.bluemoon.service;

import java.util.Map;

/** Zero-based pages, with a bounded response size for every list endpoint. */
public record PageRequest(int page, int size) {
    public PageRequest {
        if(page<0 || page>1_000_000 || size<1 || size>100)
            throw new vn.bluemoon.exception.BusinessException("Trang hoặc số dòng mỗi trang không hợp lệ.");
    }
    public static PageRequest from(Map<String,String> params) {
        Integer page=FeeFilter.integer(params.get("page"),0,1_000_000,"Trang");
        Integer size=FeeFilter.integer(params.get("size"),1,100,"Số dòng mỗi trang");
        return new PageRequest(page==null?0:page,size==null?25:size);
    }
    public long offset() { return (long)page*size; }
    public Map<String,Object> metadata(long total) {
        return Map.of("page",page,"size",size,"totalElements",total,"totalPages",(total+size-1)/size);
    }
}
