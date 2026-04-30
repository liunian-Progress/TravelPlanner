package com.qluasds.travelplanner.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * 静态资源控制器
 * <p>
 * 处理前端SPA应用的路由回退，确保所有非API路径都返回index.html。
 * controller 不设置类级 @RequestMapping，直接映射到 context root，
 * 不会与 /agent、/chat 等 API 路径冲突。
 */
@Controller
public class StaticController {

    /**
     * 处理所有非 API、非静态资源的路径，回退到 SPA index.html
     */
    @RequestMapping(value = "/{path:[^\\.]*}")
    public String redirect() {
        return "forward:/index.html";
    }
}
