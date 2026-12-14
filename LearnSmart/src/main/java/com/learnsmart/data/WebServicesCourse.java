package com.learnsmart.data;

import static com.learnsmart.data.QuestionFactory.choice;
import static com.learnsmart.data.QuestionFactory.trueFalse;

import com.learnsmart.models.Course;
import com.learnsmart.models.Difficulty;
import com.learnsmart.models.LearningResource;
import com.learnsmart.models.Quiz;

/** Study notes and quiz for IT 325 - Web Services. */
final class WebServicesCourse {
    private WebServicesCourse() { }

    static Course create() {
        Course course = new Course(6, "IT 325", "Web Services",
                "Distributed systems, SOA, HTTP, REST, SOAP, WSDL and service security.");

        course.addResource(new LearningResource(601, "HTTP methods and status codes",
                "GET reads a resource, POST often creates one, PUT replaces it and DELETE removes it. Status codes starting with 2 mean success, 4 a client error and 5 a server error. GET should be safe, and GET, PUT and DELETE are idempotent.",
                "HTTP", "Study note", Difficulty.BEGINNER));
        course.addResource(new LearningResource(602, "REST principles",
                "REST models data as resources identified by URIs and manipulated through a uniform interface. Requests are stateless, so each one carries what the server needs to process it. JSON is a common representation.",
                "REST", "Study note", Difficulty.INTERMEDIATE));
        course.addResource(new LearningResource(603, "SOAP and WSDL",
                "SOAP is an XML-based messaging protocol with an Envelope that contains an optional Header and a Body. WSDL is an XML description of a service: its operations, messages and endpoint. SOAP is commonly carried over HTTP but is not tied to it.",
                "SOAP and WSDL", "Study note", Difficulty.INTERMEDIATE));
        course.addResource(new LearningResource(604, "Securing web services",
                "HTTPS encrypts data in transit. Authentication establishes who the caller is and authorisation decides what the caller may do. Never put passwords or tokens in a URL.",
                "Security", "Study note", Difficulty.ADVANCED));

        Quiz quiz = new Quiz(6, "Web Services Quiz");
        quiz.addQuestion(choice("HTTP",
                "Which status code best reports that a new resource was created?",
                'B', "201 Created signals successful creation.",
                "200 OK", "201 Created", "204 No Content", "404 Not Found"));
        quiz.addQuestion(trueFalse("HTTP",
                "HTTP PUT is idempotent: repeating the same request has the same intended effect as sending it once.",
                true, "The resource ends in the same state."));
        quiz.addQuestion(choice("REST",
                "Which URI design is the most RESTful way to delete student 15?",
                'A', "The URI names the resource and the HTTP method names the action.",
                "DELETE /students/15", "GET /deleteStudent?id=15", "POST /students/delete/15/now", "GET /students/15/remove"));
        quiz.addQuestion(choice("REST",
                "What does statelessness mean in REST?",
                'C', "Session context is not kept by the server between requests.",
                "The server has no database", "Resources never change", "Each request carries all the information needed to process it", "Clients cannot cache responses"));
        quiz.addQuestion(choice("SOAP and WSDL",
                "What is the main purpose of a WSDL document?",
                'D', "WSDL is the service contract.",
                "Encrypting messages", "Styling web pages", "Storing user sessions", "Describing a service's operations, messages and endpoint"));
        quiz.addQuestion(trueFalse("SOAP and WSDL",
                "A SOAP message must contain a Header element.",
                false, "The Header is optional; the Envelope and Body are required."));
        quiz.addQuestion(choice("Security",
                "A logged-in user is refused access to an administrator function. Which status code fits best?",
                'B', "403 means the server understood the request but refuses it.",
                "401 Unauthorized", "403 Forbidden", "500 Internal Server Error", "301 Moved Permanently"));
        quiz.addQuestion(trueFalse("Security",
                "Using HTTPS alone is enough to decide what each authenticated user is allowed to do.",
                false, "HTTPS protects transport; authorisation rules are still required."));

        course.addQuiz(quiz);
        course.addQuiz(quickCheck());
        return course;
    }

    /** A shorter second quiz on the same topics. */
    private static Quiz quickCheck() {
        Quiz quiz = new Quiz(16, "Web Services - Quick check");
        quiz.addQuestion(QuestionFactory.choice("HTTP",
                "What does the status code 404 indicate?",
                'B', "Codes starting with 4 are client errors; 404 means not found.",
                "Success", "A client error", "A server error", "A redirect"));
        quiz.addQuestion(QuestionFactory.trueFalse("REST",
                "In REST, the server keeps each client's session state between requests.",
                false, "REST requests are stateless: each request carries what the server needs."));
        quiz.addQuestion(QuestionFactory.choice("SOAP and WSDL",
                "Which document describes the operations and endpoint of a SOAP service?",
                'C', "WSDL is the XML description of a service.",
                "JSON Schema", "The SOAP Header", "WSDL", "The URI"));
        quiz.addQuestion(QuestionFactory.trueFalse("Security",
                "Sending an API token in the URL is fine as long as HTTPS is used.",
                false, "URLs end up in logs and history; never put tokens or passwords in them."));
        quiz.addQuestion(QuestionFactory.choice("Security",
                "What is it called when the server decides what an identified caller may do?",
                'A', "Authentication establishes who the caller is; authorisation decides what they may do.",
                "Authorisation", "Authentication", "Encryption", "Serialisation"));
        return quiz;
    }
}
