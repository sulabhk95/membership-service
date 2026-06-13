package com.firstclub.membership.api;

import com.firstclub.membership.demo.DemoScenarioRunner;
import com.firstclub.membership.demo.ScenarioResult;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/demo")
public class DemoController {

    private final DemoScenarioRunner runner;

    public DemoController(DemoScenarioRunner runner) {
        this.runner = runner;
    }

    @GetMapping("/run")
    public ResponseEntity<List<ScenarioResult>> run() {
        return ResponseEntity.ok(runner.runAll());
    }
}
