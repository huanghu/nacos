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

import java.util.Map;
import java.util.Objects;

import com.alibaba.nacos.api.exception.NacosException;
import com.alibaba.nacos.api.utils.StringUtils;

/**
 * Percent gray rule for percentage-based traffic splitting.
 *
 * @author huanghu
 */
public class PercentGrayRule extends AbstractGrayRule {
    
    private static final long serialVersionUID = 1L;
    
    private double threshold;
    
    public static final String TYPE_PERCENT = "percent";
    
    public static final String VERSION = "1.0.0";
    
    public static final int PRIORITY = Integer.MAX_VALUE - 2;
    
    public static final String CLIENT_ID_LABEL = "ClientId";
    
    public PercentGrayRule() {
        super();
    }
    
    public PercentGrayRule(String rawGrayRuleExp, int priority) {
        super(rawGrayRuleExp, priority);
    }
    
    @Override
    protected void parse(String rawGrayRule) throws NacosException {
        if (StringUtils.isBlank(rawGrayRule)) {
            return;
        }
        try {
            this.threshold = Double.parseDouble(rawGrayRule);
            if (this.threshold < 0 || this.threshold > 100) {
                throw new NacosException(NacosException.INVALID_PARAM, "Invalid percentage value. Must be between 0 and 100.");
            }
        } catch (NumberFormatException e) {
            throw new NacosException(NacosException.INVALID_PARAM, "Invalid percentage format. Must be a number.");
        }
    }
    
    @Override
    public boolean match(Map<String, String> labels) {
        if (!labels.containsKey(CLIENT_ID_LABEL)) {
            return false;
        }
        
        String clientId = labels.get(CLIENT_ID_LABEL);
        if (StringUtils.isBlank(clientId)) {
            return false;
        }
        
        // Calculate hash of client ID and map to 0-100 range
        int hash = clientId.hashCode();
        double percentage = (hash & 0x7FFFFFFF) % 10000 / 100.0;
        
        return percentage < threshold;
    }
    
    @Override
    public String getType() {
        return TYPE_PERCENT;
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
        PercentGrayRule that = (PercentGrayRule) o;
        return Double.compare(that.threshold, threshold) == 0;
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(threshold);
    }
}