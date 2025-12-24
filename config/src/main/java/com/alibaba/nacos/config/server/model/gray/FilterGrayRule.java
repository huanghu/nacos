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

import java.util.Map;
import java.util.Objects;

/**
 * Filter gray rule for tag/tenant/namespace filtering and percentage bucketing.
 *
 * @author shiyiyue
 */
public class FilterGrayRule extends AbstractGrayRule {
    
    private static final String FILTER_SEPARATOR = ";";
    private static final String KEY_VALUE_SEPARATOR = "=";
    private static final String PERCENTAGE_KEY = "percentage";
    private static final String TAG_KEY = "tag";
    private static final String TENANT_KEY = "tenant";
    private static final String NAMESPACE_KEY = "namespace";
    
    private String tag;
    private String tenant;
    private String namespace;
    private int percentage = 100;
    
    public static final String TYPE_FILTER = "filter";
    
    public static final String VERSION = "1.0.0";
    
    public static final int PRIORITY = Integer.MAX_VALUE - 2;
    
    public FilterGrayRule() {
        super();
    }
    
    public FilterGrayRule(String rawGrayRuleExp, int priority) {
        super(rawGrayRuleExp, priority);
    }
    
    @Override
    protected void parse(String rawGrayRule) throws NacosException {
        if (StringUtils.isBlank(rawGrayRule)) {
            return;
        }
        String[] filters = rawGrayRule.split(FILTER_SEPARATOR);
        for (String filter : filters) {
            if (StringUtils.isBlank(filter)) {
                continue;
            }
            String[] parts = filter.split(KEY_VALUE_SEPARATOR, 2);
            if (parts.length != 2) {
                throw new NacosException("Invalid filter gray rule format: " + rawGrayRule);
            }
            String key = parts[0].trim();
            String value = parts[1].trim();
            if (PERCENTAGE_KEY.equals(key)) {
                try {
                    this.percentage = Integer.parseInt(value);
                    if (this.percentage < 0 || this.percentage > 100) {
                        throw new NacosException("Percentage must be between 0 and 100: " + value);
                    }
                } catch (NumberFormatException e) {
                    throw new NacosException("Invalid percentage value: " + value);
                }
            } else if (TAG_KEY.equals(key)) {
                this.tag = value;
            } else if (TENANT_KEY.equals(key)) {
                this.tenant = value;
            } else if (NAMESPACE_KEY.equals(key)) {
                this.namespace = value;
            } else {
                throw new NacosException("Unknown filter key: " + key);
            }
        }
    }
    
    @Override
    public boolean match(Map<String, String> labels) {
        // Check tag
        if (StringUtils.isNotBlank(tag)) {
            String clientTag = labels.get(TAG_KEY);
            if (StringUtils.isBlank(clientTag) || !tag.equals(clientTag)) {
                return false;
            }
        }
        // Check tenant
        if (StringUtils.isNotBlank(tenant)) {
            String clientTenant = labels.get(TENANT_KEY);
            if (StringUtils.isBlank(clientTenant) || !tenant.equals(clientTenant)) {
                return false;
            }
        }
        // Check namespace
        if (StringUtils.isNotBlank(namespace)) {
            String clientNamespace = labels.get(NAMESPACE_KEY);
            if (StringUtils.isBlank(clientNamespace) || !namespace.equals(clientNamespace)) {
                return false;
            }
        }
        // Check percentage
        if (percentage < 100) {
            String clientId = labels.get("clientId");
            if (StringUtils.isBlank(clientId)) {
                return false;
            }
            // Simple hash-based bucketing
            int hash = clientId.hashCode();
            int bucket = Math.abs(hash % 100);
            return bucket < percentage;
        }
        return true;
    }
    
    @Override
    public String getType() {
        return TYPE_FILTER;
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
        FilterGrayRule that = (FilterGrayRule) o;
        return percentage == that.percentage
                && Objects.equals(tag, that.tag)
                && Objects.equals(tenant, that.tenant)
                && Objects.equals(namespace, that.namespace);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(tag, tenant, namespace, percentage);
    }
}