package com.vuln.demo;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** 靶场 v2 主页面：左知识库 / 右业务场景 + 专家模式。 */
@Controller
public class RangePageController {

    @GetMapping({"/range", "/range/"})
    public String range() {
        return "range";
    }
}
