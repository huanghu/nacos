/*
 * Copyright 1999-2023 Alibaba Group Holding Ltd.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.alibaba.nacos.config.server.model.gray;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.alibaba.nacos.api.exception.NacosException;
import com.alibaba.nacos.api.utils.StringUtils;

/**
 * Composite gray rule support multiple conditions.
 *
 * @author huanghu
 */
public class CompositeGrayRule extends AbstractGrayRule {
    
    private static final String TYPE_COMPOSITE = "composite";
    
    private static final String VERSION = "1.0.0";
    
    private static final int PRIORITY = Integer.MAX_VALUE - 3;
    
    private List<GrayRule> rules = new ArrayList<>();
    
    private String operator = "AND";
    
    public CompositeGrayRule() {
        super();
    }
    
    public CompositeGrayRule(String rawGrayRuleExp, int priority) {
        super(rawGrayRuleExp, priority);
    }
    
    @Override
    protected void parse(String rawGrayRule) throws NacosException {
        if (StringUtils.isBlank(rawGrayRule)) {
            throw new NacosException(NacosException.INVALID_PARAM, "gray rule expr is blank");
        }
        
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            JsonNode json = objectMapper.readTree(rawGrayRule);
            
            // Parse operator (AND/OR)
            if (json.has("operator")) {
                this.operator = json.get("operator").asText();
                if (!"AND".equalsIgnoreCase(operator) && !"OR".equalsIgnoreCase(operator)) {
                    throw new NacosException(NacosException.INVALID_PARAM, "invalid operator: " + operator);
                }
            }
            
            // Parse rules
            if (json.has("rules")) {
                ArrayNode ruleList = (ArrayNode) json.get("rules");
                for (JsonNode ruleJson : ruleList) {
                    String type = ruleJson.get("type").asText();
                    String version = ruleJson.get("version").asText();
                    String expr = ruleJson.get("expr").asText();
                    int priority = ruleJson.has("priority") ? ruleJson.get("priority").asInt() : PRIORITY;
                    
                    ConfigGrayPersistInfo persistInfo = new ConfigGrayPersistInfo(type, version, expr, priority);
                    GrayRule rule = GrayRuleManager.constructGrayRule(persistInfo);
                    
                    if (rule != null && rule.isValid()) {
                        rules.add(rule);
                    } else {
                        throw new NacosException(NacosException.INVALID_PARAM, "invalid rule: " + ruleJson);
                    }
                }
            }
        } catch (Exception e) {
            throw new NacosException(NacosException.INVALID_PARAM, "parse composite gray rule failed: " + e.getMessage(), e);
        }
    }
    
    @Override
    public boolean match(Map<String, String> labels) {
        if (rules.isEmpty()) {
            return false;
        }
        
        if ("AND".equalsIgnoreCase(operator)) {
            for (GrayRule rule : rules) {
                if (!rule.match(labels)) {
                    return false;
                }
            }
            return true;
        } else if ("OR".equalsIgnoreCase(operator)) {
            for (GrayRule rule : rules) {
                if (rule.match(labels)) {
                    return true;
                }
            }
            return false;
        }
        
        return false;
    }
    
    @Override
    public String getType() {
        return TYPE_COMPOSITE;
    }
    
    @Override
    public String getVersion() {
        return VERSION;
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        CompositeGrayRule that = (CompositeGrayRule) o;
        return Objects.equals(rules, that.rules) && Objects.equals(operator, that.operator);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(rules, operator);
    }
}