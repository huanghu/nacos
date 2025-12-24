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

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.Objects;

/**
 * Tenant gray rule for tenant/namespace-based filtering.
 *
 * @author huanghu
 */
public class TenantGrayRule extends AbstractGrayRule {
    
    private static final long serialVersionUID = 1L;
    
    private Set<String> tenants;
    
    public static final String TYPE_TENANT = "tenant";
    
    public static final String VERSION = "1.0.0";
    
    public static final int PRIORITY = Integer.MAX_VALUE - 3;
    
    public static final String TENANT_ID_LABEL = "TenantId";
    
    public static final String NAMESPACE_ID_LABEL = "NamespaceId";
    
    public TenantGrayRule() {
        super();
    }
    
    public TenantGrayRule(String rawGrayRuleExp, int priority) {
        super(rawGrayRuleExp, priority);
    }
    
    @Override
    protected void parse(String rawGrayRule) throws NacosException {
        if (StringUtils.isBlank(rawGrayRule)) {
            return;
        }
        
        Set<String> tenants = new HashSet<>();
        String[] tenantArray = rawGrayRule.split(",");
        for (String tenant : tenantArray) {
            tenant = tenant.trim();
            if (tenant.length() > 0) {
                tenants.add(tenant);
            }
        }
        
        if (tenants.isEmpty()) {
            throw new NacosException(NacosException.INVALID_PARAM, "At least one tenant/namespace ID must be provided.");
        }
        
        this.tenants = tenants;
    }
    
    @Override
    public boolean match(Map<String, String> labels) {
        String tenantId = labels.get(TENANT_ID_LABEL);
        String namespaceId = labels.get(NAMESPACE_ID_LABEL);
        
        // Check both tenant ID and namespace ID for backward compatibility
        return (tenantId != null && tenantId.length() > 0 && tenants.contains(tenantId))
               || (namespaceId != null && namespaceId.length() > 0 && tenants.contains(namespaceId));
    }
    
    @Override
    public String getType() {
        return TYPE_TENANT;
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
        TenantGrayRule that = (TenantGrayRule) o;
        return Objects.equals(tenants, that.tenants);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(tenants);
    }
}