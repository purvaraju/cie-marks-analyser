package com.example.demo;

import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api")
public class CieController {

    public static class SubjectInput {
        public String code;
        public String name;
        public int credits;
        public double cie1;       // out of 30
        public double cie2;       // out of 30
        public double assignment; // out of 20
    }

    public static class SubjectResult {
        public String code;
        public String name;
        public int credits;
        public double cie1;
        public double cie2;
        public double testAvg;
        public double assignment;
        public double total;      // out of 50
        public double percentage;
        public String status;
        public String remark;
        public String trend;
        public String seeForAPlus; // SEE marks (out of 100) needed for 80 total
        public String seeForO;     // SEE marks (out of 100) needed for 90 total
    }

    public static class AnalysisResponse {
        public List<SubjectResult> subjects = new ArrayList<>();
        public double overallPercentage;
        public double estimatedSgpa;
        public int eligibleCount;
        public int totalSubjects;
        public int totalCredits;
        public String topSubject;
        public String weakestSubject;
    }

    @PostMapping("/analyze")
    public AnalysisResponse analyzeMarks(@RequestBody List<SubjectInput> inputs) {
        AnalysisResponse response = new AnalysisResponse();
        double totalMarksSum = 0;
        double weightedGradePoints = 0;
        int creditSum = 0;
        double maxScore = -1;
        double minScore = 101;
        String topSub = "-";
        String weakSub = "-";
        int eligible = 0;

        for (SubjectInput input : inputs) {
            SubjectResult res = new SubjectResult();
            res.code = (input.code == null || input.code.isBlank()) ? "SUB" : input.code.toUpperCase();
            res.name = (input.name == null || input.name.isBlank()) ? "Unnamed Subject" : input.name;
            res.credits = input.credits > 0 ? input.credits : 3;
            res.cie1 = input.cie1;
            res.cie2 = input.cie2;
            res.testAvg = Math.round(((input.cie1 + input.cie2) / 2.0) * 100.0) / 100.0;
            res.assignment = input.assignment;
            res.total = Math.round((res.testAvg + input.assignment) * 100.0) / 100.0;
            res.percentage = Math.round((res.total / 50.0) * 10000.0) / 100.0;

            // Progress trend between CIE 1 and CIE 2
            double diff = Math.round((input.cie2 - input.cie1) * 10.0) / 10.0;
            if (diff > 0) res.trend = "+" + diff + " ↑";
            else if (diff < 0) res.trend = diff + " ↓";
            else res.trend = "0.0 →";

            // Eligibility (minimum 40% -> 20/50)
            if (res.total >= 20) {
                res.status = "Eligible";
                eligible++;
            } else {
                res.status = "Not Eligible";
            }

            // Performance tier & estimated grade points (10-point scale)
            int gradePoint;
            if (res.total >= 45) {
                res.remark = "Outstanding";
                gradePoint = 10;
            } else if (res.total >= 40) {
                res.remark = "Excellent";
                gradePoint = 9;
            } else if (res.total >= 35) {
                res.remark = "Good";
                gradePoint = 8;
            } else if (res.total >= 25) {
                res.remark = "Average";
                gradePoint = 7;
            } else if (res.total >= 20) {
                res.remark = "Borderline";
                gradePoint = 6;
            } else {
                res.remark = "Detained Risk";
                gradePoint = 0;
            }

            // SEE Target Calculator (Final 100 = CIE 50 + SEE/2)
            double reqAPlus = (80.0 - res.total) * 2.0;
            double reqO = (90.0 - res.total) * 2.0;
            res.seeForAPlus = reqAPlus <= 0 ? "Secured" : (reqAPlus > 100 ? "Not Possible" : Math.ceil(reqAPlus) + "/100");
            res.seeForO = reqO <= 0 ? "Secured" : (reqO > 100 ? "Not Possible" : Math.ceil(reqO) + "/100");

            if (res.total > maxScore) {
                maxScore = res.total;
                topSub = res.name + " (" + res.total + "/50)";
            }
            if (res.total < minScore) {
                minScore = res.total;
                weakSub = res.name + " (" + res.total + "/50)";
            }

            totalMarksSum += res.total;
            weightedGradePoints += (gradePoint * res.credits);
            creditSum += res.credits;
            response.subjects.add(res);
        }

        response.totalSubjects = inputs.size();
        response.totalCredits = creditSum;
        response.eligibleCount = eligible;
        response.overallPercentage = inputs.isEmpty() ? 0 :
                Math.round((totalMarksSum / (inputs.size() * 50.0)) * 10000.0) / 100.0;
        response.estimatedSgpa = creditSum == 0 ? 0 :
                Math.round((weightedGradePoints / creditSum) * 100.0) / 100.0;
        response.topSubject = topSub;
        response.weakestSubject = weakSub;

        return response;
    }
}
