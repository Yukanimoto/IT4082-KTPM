package vn.bluemoon.service;

import java.util.List;
import java.util.Map;

public record PageResult(List<Map<String,Object>> content, Map<String,Object> pagination,
                         Map<String,Object> summary) { }
