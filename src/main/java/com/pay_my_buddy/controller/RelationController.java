package com.pay_my_buddy.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/relation")
public class RelationController {


    @GetMapping
    public String showAddFriendForm(){
        return "relation";
    }
}
