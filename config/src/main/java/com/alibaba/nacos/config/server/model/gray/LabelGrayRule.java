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

import com.alibaba.nacos.api.exception.NacosException;
import com.alibaba.nacos.api.utils.StringUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Label gray rule for key-value label-based filtering.
 *
 * @author huanghu
 */
public class LabelGrayRule extends AbstractGrayRule {
    
    private static final long serialVersionUID = 1L;
    
    private Map<String, String> labelFilters;
    
    public static final String TYPE_LABEL = "label";
    
    public static final String VERSION = "1.0.0";
    
    public static final int PRIORITY = Integer.MAX_VALUE - 4;
    
    public LabelGrayRule() {
        super();
    }
    
    public LabelGrayRule(String rawGrayRuleExp, int priority) {
        super(rawGrayRuleExp, priority);
    }
    
    @Override
    protected void parse(String rawGrayRule) throws NacosException {
        if (StringUtils.isBlank(rawGrayRule)) {
            return;
        }
        
        Map<String, String> labelFilters = new HashMap<>();
        String[] labelPairs = rawGrayRule.split(",");
        
        for (String pair : labelPairs) {
            pair = pair.trim();
            if (StringUtils.isBlank(pair)) {
                continue;
            }
            
            String[] keyValue = pair.split("=", 2);
            if (keyValue.length != 2) {
                throw new NacosException(NacosException.INVALID_PARAM, "Invalid label format. Must be key=value, separated by commas.");
            }
            
            String key = keyValue[0].trim();
            String value = keyValue[1].trim();
            
            if (key.length() == 0 || value.length() == 0) {
                throw new NacosException(NacosException.INVALID_PARAM, "Invalid label format. Key and value must not be empty.");
            }
            
            labelFilters.put(key, value);
        }
        
        if (labelFilters.isEmpty()) {
            throw new NacosException(NacosException.INVALID_PARAM, "At least one label must be provided.");
        }
        
        this.labelFilters = labelFilters;
    }
    
    @Override
    public boolean match(Map<String, String> labels) {
        if (labels == null || labels.isEmpty()) {
            return false;
        }
        
        // Check all label filters must match
        for (Map.Entry<String, String> entry : labelFilters.entrySet()) {
            String key = entry.getKey();
            String expectedValue = entry.getValue();
            
            if (!labels.containsKey(key) || !expectedValue.equals(labels.get(key))) {
                return false;
            }
        }
        
        return true;
    }
    
    @Override
    public String getType() {
        return TYPE_LABEL;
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
        LabelGrayRule that = (LabelGrayRule) o;
        return Objects.equals(labelFilters, that.labelFilters);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(labelFilters);
    }
}