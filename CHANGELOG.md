# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/).

## [Unreleased] - December 2025

### Fixed

#### Hybrid Execution Mode - Test Execution Not Starting

Fixed a critical issue where test executions were not starting when using "Local Devices" (Hybrid execution mode). The browser window would not open and tests remained in "Queued" status indefinitely.

**Root Cause:**
The server was querying for test results with `NOT_EXECUTED` status instead of `QUEUED` status when fetching pending test cases for Hybrid execution.

**Changes Made:**

**Server Side:**
- `AgentExecutionService.java`: Updated `fetchNextPendingTestCases()` to use `findPendingTestSuiteResultsByResult()` method with `ResultConstant.QUEUED`
- `TestSuiteResultRepository.java`: Added `findPendingTestSuiteResultsByResult()` method to query by result status
- `TestDeviceResultRepository.java`: Added `findPendingTestDeviceResultsByResult()` method
- `TestSuiteResultService.java`: Added service method to fetch pending results by status
- `TestDeviceResultService.java`: Added service method to fetch pending results by status

**Local Agent Side:**
- `LocalTestPlanRunTask.java`: Changed from constructor injection to field injection (`@Autowired`) for Spring-managed beans. This is required because the class is a prototype-scoped bean created via `applicationContext.getBean(Class, args)`, which only passes the specified constructor arguments.

**Files Modified:**
- `server/src/main/java/com/testsigma/service/AgentExecutionService.java`
- `server/src/main/java/com/testsigma/repository/TestSuiteResultRepository.java`
- `server/src/main/java/com/testsigma/repository/TestDeviceResultRepository.java`
- `server/src/main/java/com/testsigma/service/TestSuiteResultService.java`
- `server/src/main/java/com/testsigma/service/TestDeviceResultService.java`
- `local-agent/src/main/java/com/testsigma/agent/tasks/LocalTestPlanRunTask.java`

### Technical Notes

#### Spring Bean Injection in Prototype-Scoped Beans

When using `applicationContext.getBean(Class, args)` to create prototype-scoped beans, Spring only passes the provided constructor arguments. Any Spring-managed dependencies must use field injection (`@Autowired`) rather than constructor injection.

**Incorrect (causes BeanCreationException):**
```java
public class MyPrototypeBean {
    private final MyService service;  // Spring bean
    private final MyEntity entity;    // Passed via getBean()
    
    public MyPrototypeBean(MyService service, MyEntity entity) {
        // Spring can't inject 'service' when getBean(Class, entity) is called
    }
}
```

**Correct:**
```java
public class MyPrototypeBean {
    @Autowired
    private MyService service;  // Field injection for Spring beans
    
    private final MyEntity entity;
    
    public MyPrototypeBean(MyEntity entity) {
        this.entity = entity;  // Only non-Spring dependencies in constructor
    }
}
```

## [Previous Versions]

See GitHub release history for changes prior to December 2025.
