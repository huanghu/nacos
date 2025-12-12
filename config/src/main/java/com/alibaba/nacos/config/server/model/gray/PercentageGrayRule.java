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
import com.google.common.hash.Hashing;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;

/**
 * Percentage gray rule.
 *
 * @author huanghu
 */
public class PercentageGrayRule extends AbstractGrayRule {
    
    private static final String TYPE_PERCENTAGE = "percentage";
    
    private static final String VERSION = "1.0.0";
    
    private static final int PRIORITY = Integer.MAX_VALUE - 2;
    
    private int percentage;
    
    private String hashKey = "ip";
    
    public PercentageGrayRule() {
        super();
    }
    
    public PercentageGrayRule(String rawGrayRuleExp, int priority) {
        super(rawGrayRuleExp, priority);
    }
    
    @Override
    protected void parse(String rawGrayRule) throws NacosException {
        if (StringUtils.isBlank(rawGrayRule)) {
            throw new NacosException(NacosException.INVALID_PARAM, "gray rule expr is blank");
        }
        
        // Parse percentage and hashKey (format: "percentage[10]" or "percentage[10:ip]")
        if (rawGrayRule.startsWith("percentage[")) {
            String content = rawGrayRule.substring(11, rawGrayRule.length() - 1);
            String[] parts = content.split(":");
            
            if (parts.length >= 1) {
                try {
                    this.percentage = Integer.parseInt(parts[0]);
                    if (percentage < 0 || percentage > 100) {
                        throw new NacosException(NacosException.INVALID_PARAM, "percentage must be between 0 and 100");
                    }
                } catch (NumberFormatException e) {
                    throw new NacosException(NacosException.INVALID_PARAM, "invalid percentage value: " + parts[0]);
                }
            }
            
            if (parts.length >= 2) {
                this.hashKey = parts[1];
            }
        } else {
            throw new NacosException(NacosException.INVALID_PARAM, "invalid percentage gray rule format");
        }
    }
    
    @Override
    public boolean match(Map<String, String> labels) {
        if (percentage <= 0) {
            return false;
        }
        
        if (percentage >= 100) {
            return true;
        }
        
        String value = labels.get(hashKey);
        if (StringUtils.isBlank(value)) {
            return false;
        }
        
        // Calculate hash value and convert to 0-99 range
        int hash = Hashing.murmur3_32_fixed().hashString(value, StandardCharsets.UTF_8).asInt();
        int normalizedHash = Math.abs(hash) % 100;
        
        return normalizedHash < percentage;
    }
    
    @Override
    public String getType() {
        return TYPE_PERCENTAGE;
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
        PercentageGrayRule that = (PercentageGrayRule) o;
        return percentage == that.percentage && Objects.equals(hashKey, that.hashKey);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(percentage, hashKey);
    }
}