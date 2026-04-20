package com.qluasds.travelplanner.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * 静态资源控制器
 * <p>
 * 处理前端SPA应用的路由，确保所有路径都返回index.html
 */
@Controller
@RequestMapping("/api")
public class StaticController {

    /**
     * 处理根路径
     */
    @GetMapping("/")
    public String index() {
        return "index.html";
    }

    /**
     * 处理所有非API路径，确保SPA路由正常工作
     */
    @RequestMapping(value = "/{path:[^\\.]*}")
    public String redirect() {
        return "index.html";
    }

    /**
     * 处理嵌套路径，确保SPA路由正常工作
     */
    @RequestMapping(value = "/{path:[^\\.]*}/**")
    public String redirectNested() {
        return "index.html";
    }
}
