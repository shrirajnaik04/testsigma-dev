package com.testsigma.controller.recorder;

import com.testsigma.dto.RestStepResponseDTO;
import com.testsigma.dto.TestStepDTO;
import com.testsigma.exception.ResourceNotFoundException;
import com.testsigma.exception.TestsigmaException;
import com.testsigma.mapper.ForLoopConditionsMapper;
import com.testsigma.mapper.TestStepMapper;
import com.testsigma.mapper.recorder.TestStepRecorderMapper;
import com.testsigma.mapper.recorder.UiIdentifierMapper;
import com.testsigma.model.*;
import com.testsigma.model.recorder.*;
import com.testsigma.service.ElementService;
import com.testsigma.service.ForLoopConditionService;
import com.testsigma.service.NaturalTextActionsService;
import com.testsigma.service.TestStepService;
import com.testsigma.specification.TestStepSpecificationsBuilder;
import com.testsigma.util.HttpClient;
import com.testsigma.web.request.ElementRequest;
import com.testsigma.web.request.ForLoopConditionRequest;
import com.testsigma.web.request.RestStepRequest;
import com.testsigma.web.request.TestStepRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.sql.Timestamp;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RestController
@RequestMapping(path = "/os_recorder/v2/test_steps", produces = MediaType.APPLICATION_JSON_VALUE)
@Log4j2
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
public class TestStepsRecorderController {

    private final HttpClient httpClient;
    private final TestStepService service;
    private final TestStepMapper mapper;
    private final ElementService elementService;
    private final UiIdentifierMapper uiIdentifierMapper;
    private final TestStepRecorderMapper testStepRecorderMapper;
    private final ForLoopConditionService forLoopConditionsService;
    private final ForLoopConditionsMapper forLoopConditionsMapper;
    private final NaturalTextActionsService naturalTextActionsService;

    @RequestMapping(path = "/fetch_rest_response", method = RequestMethod.POST)
    public RestStepResponseDTO fetchApiResponse(@RequestBody RestStepRequest restStepRequest) {
        log.debug("GET /os_recorder/v2/test_steps/fetch_rest_response with request" + restStepRequest);
        return this.httpClient.execute(restStepRequest);
    }

    @RequestMapping(method = RequestMethod.GET)
    public Page<TestStepRecorderDTO> index(TestStepSpecificationsBuilder builder,
            @PageableDefault(size = Integer.MAX_VALUE) Pageable pageable) {
        log.debug("GET /os_recorder/v2/test_steps ");
        // Translate stepOrder to position for sorting
        pageable = translateSortParameters(pageable);
        Specification<TestStep> spec = builder.build();
        Page<TestStep> testStep = this.service.findAll(spec, pageable);
        List<TestStepDTO> testDataDTOS = mapper.mapDTOs(testStep.getContent());
        testDataDTOS = this.service.filterWhileParentSteps(testDataDTOS);
        List<TestStepRecorderDTO> testStepRecorderDTOS = testStepRecorderMapper.mapDTOs(testDataDTOS);
        testStepRecorderDTOS = this.service.setNestedChildElements(testStepRecorderDTOS);
        testStepRecorderDTOS = this.service.setForLoopConditions(testStepRecorderDTOS);
        return new PageImpl<>(testStepRecorderDTOS, pageable, testStep.getTotalElements());
    }

    private Pageable translateSortParameters(Pageable pageable) {
        if (pageable.getSort().isSorted()) {
            List<Sort.Order> newOrders = new java.util.ArrayList<>();
            for (Sort.Order order : pageable.getSort()) {
                String property = order.getProperty();
                // Map stepOrder to position
                if ("stepOrder".equals(property)) {
                    property = "position";
                }
                newOrders.add(new Sort.Order(order.getDirection(), property));
            }
            return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(newOrders));
        }
        return pageable;
    }

    @DeleteMapping(path = "/{id}")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void destroy(@PathVariable(value = "id") Long id) throws ResourceNotFoundException {
        log.debug("DELETE /os_recorder/v2/test_steps with id::" + id);
        TestStep testStep = this.service.find(id);
        service.destroy(testStep, true);
    }

    @PutMapping(path = "/{id}")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public TestStepRecorderDTO update(@PathVariable(value = "id") Long id, @RequestBody TestStepRecorderRequest request)
            throws TestsigmaException {
        log.debug("PUT /os_recorder/test_steps with id::" + id + " request::" + request);
        TestStep testStep = this.service.find(id);
        TestStepRecorderDTO testStepRecorderDTO;
        TestStepDTO testStepDTO;
        Long parentStepId;
        if (request.getType() == TestStepType.NLP_TEXT) {
            request.setType(TestStepType.ACTION_TEXT);
        }
        if (request.getIsStepRecorder() && request.getElementRequest() != null) {
            log.info("Update Test step from Step recorder");
            UiIdentifierRequest uiIdentifierRequest = request.getElementRequest();
            ElementRequest elementRequest = uiIdentifierMapper.mapRequest(uiIdentifierRequest);
            Element element = uiIdentifierMapper.map(elementRequest);
            element = elementService.createUiIdentifierFromRecorder(element);
            request.getDataMap().setUiIdentifier(element.getName());

            TestStepRequest testStepRequest = testStepRecorderMapper.mapRequest(request);
            replaceCamelCase(testStepRequest.getDataMap());
            mapper.merge(testStepRequest, testStep);
            testStep.setUpdatedDate(new Timestamp(Calendar.getInstance().getTimeInMillis()));

            if (testStep.getParentId() != null)
                testStep.setDisabled(this.service.find(testStep.getParentId()).getDisabled());
            parentStepId = testStep.getParentId();
            testStep = this.service.update(testStep, true);
            testStepDTO = mapper.mapDTO(testStep);

            testStepRecorderDTO = testStepRecorderMapper.mapDTO(testStepDTO);
            testStepRecorderDTO.setUiIdentifierDTO(uiIdentifierMapper.mapDTO(uiIdentifierMapper.map(element)));
        } else {
            TestStepRequest testStepRequest = testStepRecorderMapper.mapRequest(request);
            replaceCamelCase(testStepRequest.getDataMap());
            parentStepId = testStepRequest.getParentId();
            testStep = this.service.update(mapper.map(testStepRequest), true);
            testStepDTO = mapper.mapDTO(testStep);
            testStepRecorderDTO = testStepRecorderMapper.mapDTO(testStepDTO);
        }

        if (request.getForLoopCondition() != null) {
            Optional<ForLoopCondition> forLoopConditionOptional = forLoopConditionsService
                    .findByTestStepId(testStepDTO.getId());
            ForLoopCondition forLoopCondition = new ForLoopCondition();
            if (forLoopConditionOptional.isPresent()) {
                forLoopCondition = forLoopConditionOptional.get();
            }
            ForLoopConditionRequest forLoopConditionRequestV1 = forLoopConditionsMapper
                    .getForConditionEntity(request.getForLoopCondition());
            forLoopConditionsMapper.merge(forLoopCondition, forLoopConditionRequestV1);
            forLoopCondition.setTestStepId(testStep.getId());
            forLoopCondition = forLoopConditionsService.save(forLoopCondition);
            testStepRecorderDTO.setForLoopCondition(forLoopConditionsMapper.getForLoopConditionDTO(forLoopCondition));

        }
        testStepRecorderDTO.setParentId(parentStepId);
        return testStepRecorderDTO;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TestStepRecorderDTO create(@RequestBody TestStepRecorderRequest request) throws TestsigmaException {
        log.debug("POST /os_recorder/test_steps with request::" + request);
        TestStepRecorderDTO testStepRecorderDTO;
        TestStepDTO testStepDTO;
        Long parentStepId;
        if (request.getType() == TestStepType.NLP_TEXT) {
            request.setType(TestStepType.ACTION_TEXT);
        }

        // Extract test data from action text if dataMap is null and templateId is
        // provided
        extractAndPopulateTestData(request);

        // Debug: Log test data after extraction
        if (request.getDataMap() != null && request.getDataMap().getTestData() != null) {
            log.info("After extractAndPopulateTestData - testData: {}", request.getDataMap().getTestData());
        } else {
            log.info("After extractAndPopulateTestData - testData is null or empty. DataMap: {}", request.getDataMap());
        }

        TestStepRequest testStepRequest;
        TestStep testStep;
        if (request.getIsStepRecorder() && request.getElementRequest() != null) {
            log.info("Create Test step from Step recorder (element-based)");
            UiIdentifierRequest uiIdentifierRequest = request.getElementRequest();
            ElementRequest elementRequest = uiIdentifierMapper.mapRequest(uiIdentifierRequest);
            Element element = uiIdentifierMapper.map(elementRequest);
            element = elementService.createUiIdentifierFromRecorder(element);

            // Initialize dataMap if null before setting uiIdentifier (preserve existing
            // testData)
            if (request.getDataMap() == null) {
                request.setDataMap(new TestStepRecorderDataMap());
            }
            request.getDataMap().setUiIdentifier(element.getName());

            log.info("Before mapRequest - request.dataMap.testData: {}", request.getDataMap().getTestData());

            testStepRequest = testStepRecorderMapper.mapRequest(request);
            log.info("After mapRequest - testStepRequest.dataMap: {}", testStepRequest.getDataMap());
            log.info("After mapRequest - testStepRequest.dataMap.testData: {}",
                    testStepRequest.getDataMap() != null ? testStepRequest.getDataMap().getTestData() : "null");

            replaceCamelCase(testStepRequest.getDataMap());
            log.info("After replaceCamelCase - testStepRequest.dataMap.testData: {}",
                    testStepRequest.getDataMap() != null ? testStepRequest.getDataMap().getTestData() : "null");

            testStep = mapper.map(testStepRequest);
            parentStepId = testStep.getParentId();
            testStep.setCreatedDate(new Timestamp(Calendar.getInstance().getTimeInMillis()));
            if (testStep.getPosition() == null) {
                Optional<TestStep> lastTestStep = service
                        .findTopByTestCaseIdOrderByPositionDesc(testStep.getTestCaseId());
                int position = lastTestStep.isPresent() ? lastTestStep.get().getPosition() + 1 : 0;
                testStep.setPosition(position);
            }
            if (testStep.getParentId() != null)
                testStep.setDisabled(this.service.find(testStep.getParentId()).getDisabled());
            testStep = service.create(testStep, true);
            testStepDTO = mapper.mapDTO(testStep);

            testStepRecorderDTO = testStepRecorderMapper.mapDTO(testStepDTO);
            testStepRecorderDTO.setUiIdentifierDTO(uiIdentifierMapper.mapDTO(uiIdentifierMapper.map(element)));
        } else {
            testStepRequest = testStepRecorderMapper.mapRequest(request);
            replaceCamelCase(testStepRequest.getDataMap());
            testStep = mapper.map(testStepRequest);
            parentStepId = testStep.getParentId();
            if (testStep.getPosition() == null) {
                Optional<TestStep> lastTestStep = service
                        .findTopByTestCaseIdOrderByPositionDesc(testStep.getTestCaseId());
                int position = lastTestStep.isPresent() ? lastTestStep.get().getPosition() + 1 : 0;
                testStep.setPosition(position);
            }
            testStep = service.create(testStep, true);
            testStepDTO = mapper.mapDTO(testStep);
            testStepRecorderDTO = testStepRecorderMapper.mapDTO(testStepDTO);
        }
        if (testStepRecorderDTO.getUiIdentifierDTO() != null) {
            testStepRecorderDTO.getDataMap().setUiIdentifier(testStepRecorderDTO.getUiIdentifierDTO().getName());
        }
        if (request.getForLoopCondition() != null) {
            ForLoopConditionRequest forLoopConditionRequestV1 = forLoopConditionsMapper
                    .getForConditionEntity(request.getForLoopCondition());
            ForLoopCondition forLoopCondition = forLoopConditionsMapper.map(forLoopConditionRequestV1);
            forLoopCondition.setTestStepId(testStep.getId());
            forLoopCondition.setTestCaseId(testStepRecorderDTO.getTestCaseId());
            forLoopCondition = forLoopConditionsService.save(forLoopCondition);
            testStepRecorderDTO.setForLoopCondition(forLoopConditionsMapper.getForLoopConditionDTO(forLoopCondition));
        }
        testStepRecorderDTO.setParentId(parentStepId);
        return testStepRecorderDTO;
    }

    @DeleteMapping(value = "/bulk_delete")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void bulkDelete(@RequestParam(value = "ids[]") Long[] ids) throws ResourceNotFoundException {
        log.debug("DELETE /os_recorder/test_steps/bulk_update_properties with ids::" + Arrays.toString(ids));
        for (Long id : ids) {
            TestStep step = this.service.find(id);
            this.service.destroy(step, true);
        }
    }

    @PutMapping(value = "/bulk_update_properties")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void bulkUpdateProperties(@RequestParam(value = "ids[]") Long[] ids,
            @RequestParam(value = "waitTime", required = false) Integer waitTime,
            @RequestParam(value = "priority", required = false) TestStepPriority testStepPriority,
            @RequestParam(value = "disabled", required = false) Boolean disabled,
            @RequestParam(value = "ignoreStepResult", required = false) Boolean ignoreStepResult,
            @RequestParam(value = "visualEnabled", required = false) Boolean visualEnabled)
            throws ResourceNotFoundException {

        log.debug(
                "PUT /os_recorder/test_steps/bulk_update_properties with ids::" + Arrays.toString(ids) + " waitTime ::"
                        + waitTime + " priority ::" + testStepPriority + " disabled ::" + disabled
                        + " ignoreStepResult ::" + ignoreStepResult);
        this.service.bulkUpdateProperties(ids, testStepPriority, waitTime, disabled, ignoreStepResult, visualEnabled,
                true);
    }

    @PutMapping(value = "/bulk_update")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public List<TestStepRecorderDTO> bulkUpdate(@RequestBody List<TestStepRecorderRequest> requests)
            throws TestsigmaException {
        log.debug("PUT /os_recorder/bulk_update");
        List<TestStepRecorderDTO> testStepRecorderDTOS = new ArrayList<>();
        for (TestStepRecorderRequest request : requests) {
            TestStep testStep = this.service.find(request.getId());
            TestStepRecorderDTO testStepRecorderDTO;
            TestStepDTO testStepDTO;
            if (request.getType() == TestStepType.NLP_TEXT) {
                request.setType(TestStepType.ACTION_TEXT);
            }
            if (request.getIsStepRecorder() && request.getElementRequest() != null) {
                log.info("Update Test step from Step recorder");
                UiIdentifierRequest uiIdentifierRequest = request.getElementRequest();
                ElementRequest elementRequest = uiIdentifierMapper.mapRequest(uiIdentifierRequest);
                Element element = uiIdentifierMapper.map(elementRequest);
                element = elementService.createUiIdentifierFromRecorder(element);
                request.getDataMap().setUiIdentifier(element.getName());

                TestStepRequest testStepRequest = testStepRecorderMapper.mapRequest(request);
                mapper.merge(testStepRequest, testStep);
                testStep.setUpdatedDate(new Timestamp(Calendar.getInstance().getTimeInMillis()));

                if (testStep.getParentId() != null)
                    testStep.setDisabled(this.service.find(testStep.getParentId()).getDisabled());
                testStep = this.service.update(testStep, true);
                testStepDTO = mapper.mapDTO(testStep);

                testStepRecorderDTO = testStepRecorderMapper.mapDTO(testStepDTO);
                testStepRecorderDTO.setUiIdentifierDTO(uiIdentifierMapper.mapDTO(uiIdentifierMapper.map(element)));
            } else {
                TestStepRequest testStepRequest = testStepRecorderMapper.mapRequest(request);
                testStep = this.service.update(mapper.map(testStepRequest), true);
                testStepDTO = mapper.mapDTO(testStep);
                testStepRecorderDTO = testStepRecorderMapper.mapDTO(testStepDTO);
            }
            if (request.getForLoopCondition() != null) {
                Optional<ForLoopCondition> forLoopConditionOptional = forLoopConditionsService
                        .findByTestStepId(testStepDTO.getId());
                ForLoopCondition forLoopCondition = new ForLoopCondition();
                if (forLoopConditionOptional.isPresent()) {
                    forLoopCondition = forLoopConditionOptional.get();
                }
                ForLoopConditionRequest forLoopConditionRequestV1 = forLoopConditionsMapper
                        .getForConditionEntity(request.getForLoopCondition());
                forLoopConditionsMapper.merge(forLoopCondition, forLoopConditionRequestV1);
                forLoopCondition.setTestStepId(testStep.getId());
                forLoopCondition = forLoopConditionsService.save(forLoopCondition);
                testStepRecorderDTO
                        .setForLoopCondition(forLoopConditionsMapper.getForLoopConditionDTO(forLoopCondition));
            }
            testStepRecorderDTOS.add(testStepRecorderDTO);
        }
        return testStepRecorderDTOS;
    }

    private void replaceCamelCase(TestStepDataMap testStepDataMap) {
        if (testStepDataMap == null || testStepDataMap.getTestData() == null) {
            return;
        }
        Map<String, TestStepNlpData> testDataMap = new HashMap<>();
        for (Iterator<String> keys = testStepDataMap.getTestData().keySet().iterator(); keys.hasNext();) {
            String key = keys.next();
            TestStepNlpData testStepNlpData = testStepDataMap.getTestData().get(key);
            if (key.equals("testData1")) {
                testDataMap.put("test-data1", testStepNlpData);
            } else if (key.equals("testData2")) {
                testDataMap.put("test-data2", testStepNlpData);
            } else {
                testDataMap.put("test-data", testStepNlpData);
            }
        }
        testStepDataMap.setTestData(testDataMap);
    }

    /**
     * Extracts test data values from the action text by comparing it with the NLP
     * template's natural text.
     * This is needed because the recorder extension sends the full action text
     * (e.g., "Click on the Refresh button in the browser")
     * but doesn't send the dataMap with testData populated. We need to extract
     * "Refresh" from the action text
     * and populate it in the dataMap.
     */
    private void extractAndPopulateTestData(TestStepRecorderRequest request) {
        log.info("=== extractAndPopulateTestData called ===");
        log.info("request.action: {}", request.getAction());
        log.info("request.templateId: {}", request.getTemplateId());
        log.info("request.dataMap: {}", request.getDataMap());
        if (request.getDataMap() != null) {
            log.info("request.dataMap.testData: {}", request.getDataMap().getTestData());
        }

        // Only process if dataMap is null OR dataMap.testData is null
        if (request.getDataMap() != null && request.getDataMap().getTestData() != null
                && !request.getDataMap().getTestData().isEmpty()) {
            log.info("Skipping extraction - testData already present");
            return; // dataMap already has testData, no need to extract
        }

        if (request.getAction() == null || request.getTemplateId() == null) {
            log.info("Skipping extraction - action or templateId is null");
            return;
        }

        try {
            NaturalTextActions nlpTemplate = naturalTextActionsService.findById(request.getTemplateId().longValue());
            String naturalText = nlpTemplate.getNaturalText();
            String actionText = request.getAction();

            if (naturalText == null) {
                return;
            }

            log.debug("Extracting test data from action: '{}' using template: '{}'", actionText, naturalText);

            // Extract all placeholders from the template (e.g., ${test-data}, ${element},
            // ${test-data1}, ${test-data2})
            Map<String, String> extractedValues = extractPlaceholderValues(naturalText, actionText);

            if (extractedValues.isEmpty()) {
                return;
            }

            // Initialize dataMap if null
            if (request.getDataMap() == null) {
                request.setDataMap(new TestStepRecorderDataMap());
            }

            // Populate testData with extracted values
            Map<String, RecorderTestStepNlpData> testDataMap = new HashMap<>();
            for (Map.Entry<String, String> entry : extractedValues.entrySet()) {
                String placeholder = entry.getKey();
                String value = entry.getValue();

                // Only populate test-data placeholders (not element, attribute, etc.)
                if (placeholder.startsWith("test-data")) {
                    RecorderTestStepNlpData nlpData = new RecorderTestStepNlpData();
                    nlpData.setValue(value);
                    nlpData.setType("raw");
                    testDataMap.put(placeholder, nlpData);
                    log.debug("Extracted test data: {} = {}", placeholder, value);
                }
            }

            if (!testDataMap.isEmpty()) {
                request.getDataMap().setTestData(testDataMap);
            }

        } catch (Exception e) {
            log.warn("Failed to extract test data from action text: {}", e.getMessage());
        }
    }

    /**
     * Extracts placeholder values by converting the natural text template to a
     * regex pattern and matching it against the action text.
     * 
     * For example:
     * Template: "Enter ${test-data} in the #{element} field"
     * Action: "Enter test@email.com in the Email Input field"
     * Returns: {"test-data": "test@email.com"}
     * 
     * This method tracks which capture groups correspond to test-data placeholders
     * vs other placeholders (like #{element}) to correctly extract values.
     */
    private Map<String, String> extractPlaceholderValues(String template, String actionText) {
        Map<String, String> result = new HashMap<>();

        // Find all placeholders and track their positions and types
        List<PlaceholderInfo> allPlaceholders = new ArrayList<>();

        // Find ${...} placeholders (test-data)
        Pattern testDataPattern = Pattern.compile("\\$\\{([^}]+)\\}");
        Matcher testDataMatcher = testDataPattern.matcher(template);
        while (testDataMatcher.find()) {
            allPlaceholders.add(new PlaceholderInfo(testDataMatcher.start(), testDataMatcher.group(1), true));
        }

        // Find #{...} placeholders (elements, attributes, etc.)
        Pattern elementPattern = Pattern.compile("#\\{([^}]+)\\}");
        Matcher elementMatcher = elementPattern.matcher(template);
        while (elementMatcher.find()) {
            allPlaceholders.add(new PlaceholderInfo(elementMatcher.start(), elementMatcher.group(1), false));
        }

        // Sort by position in template
        allPlaceholders.sort((a, b) -> Integer.compare(a.position, b.position));

        log.debug("Found placeholders in template order: {}", allPlaceholders);

        // Replace placeholders with unique markers first, THEN escape
        String workingPattern = template;
        int offset = 0;
        List<Boolean> isTestDataGroup = new ArrayList<>();
        List<String> testDataNames = new ArrayList<>();

        for (PlaceholderInfo ph : allPlaceholders) {
            String placeholder = ph.isTestData
                    ? "${" + ph.name + "}"
                    : "#{" + ph.name + "}";
            String marker = "<<<CAPTURE_GROUP_" + isTestDataGroup.size() + ">>>";

            int start = workingPattern.indexOf(placeholder);
            if (start >= 0) {
                workingPattern = workingPattern.substring(0, start) + marker
                        + workingPattern.substring(start + placeholder.length());
            }

            isTestDataGroup.add(ph.isTestData);
            if (ph.isTestData) {
                testDataNames.add(ph.name);
            }
        }

        // Now escape regex special characters
        workingPattern = Pattern.quote(workingPattern);
        // Pattern.quote wraps in \Q...\E, we need to handle our markers
        workingPattern = workingPattern.replace("\\Q", "").replace("\\E", "");
        workingPattern = escapeRegexSpecialChars(workingPattern);

        // Replace markers with capture groups
        for (int i = 0; i < isTestDataGroup.size(); i++) {
            workingPattern = workingPattern.replace("<<<CAPTURE_GROUP_" + i + ">>>", "(.+?)");
        }

        log.info("Regex pattern: {}", workingPattern);
        log.info("Matching against action text: {}", actionText);

        try {
            Pattern pattern = Pattern.compile(workingPattern, Pattern.CASE_INSENSITIVE);
            Matcher matcher = pattern.matcher(actionText);

            if (matcher.matches()) {
                log.info("Matcher matches! Group count: {}", matcher.groupCount());

                int testDataIndex = 0;
                for (int groupNum = 1; groupNum <= matcher.groupCount()
                        && groupNum <= isTestDataGroup.size(); groupNum++) {
                    if (isTestDataGroup.get(groupNum - 1)) {
                        // This group is for a test-data placeholder
                        String value = matcher.group(groupNum);
                        if (value != null && !value.isEmpty() && testDataIndex < testDataNames.size()) {
                            result.put(testDataNames.get(testDataIndex), value);
                            log.info("Extracted test-data: {} = {}", testDataNames.get(testDataIndex), value);
                        }
                        testDataIndex++;
                    } else {
                        log.info("Skipping element group {}: {}", groupNum, matcher.group(groupNum));
                    }
                }
            } else {
                log.info("Matcher did NOT match action text");
            }
        } catch (Exception e) {
            log.warn("Failed to match action text with template pattern: {}", e.getMessage());
        }

        return result;
    }

    private String escapeRegexSpecialChars(String input) {
        StringBuilder escaped = new StringBuilder();
        for (char c : input.toCharArray()) {
            if ("\\[]{}()^$.|*+?".indexOf(c) >= 0) {
                escaped.append('\\');
            }
            escaped.append(c);
        }
        return escaped.toString();
    }

    /**
     * Helper class to track placeholder information
     */
    private static class PlaceholderInfo {
        int position;
        String name;
        boolean isTestData;

        PlaceholderInfo(int position, String name, boolean isTestData) {
            this.position = position;
            this.name = name;
            this.isTestData = isTestData;
        }

        @Override
        public String toString() {
            return (isTestData ? "${" : "#{") + name + "}" + "@" + position;
        }
    }
}
