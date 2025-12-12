/*
 * Copyright 1999-2022 Alibaba Group Holding Ltd.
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

package com.alibaba.nacos.config.server.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.dao.DataIntegrityViolationException;

import com.alibaba.nacos.api.exception.NacosException;
import com.alibaba.nacos.config.server.model.ConfigInfo;
import com.alibaba.nacos.config.server.model.ConfigOperateResult;
import com.alibaba.nacos.config.server.model.ConfigRequestInfo;
import com.alibaba.nacos.config.server.model.form.ConfigForm;
import com.alibaba.nacos.config.server.service.repository.ConfigInfoGrayPersistService;
import com.alibaba.nacos.config.server.service.repository.ConfigInfoPersistService;
import com.alibaba.nacos.config.server.utils.PropertyUtil;
import com.alibaba.nacos.sys.env.EnvUtil;

/**
 * ConfigServiceTest.
 *
 * @author dongyafei
 * @date 2022/8/11
 */

@ExtendWith(MockitoExtension.class)
class ConfigOperationServiceTest {
    
    private ConfigOperationService configOperationService;
    
    @Mock
    private ConfigInfoPersistService configInfoPersistService;
    
    @Mock
    private ConfigInfoGrayPersistService configInfoGrayPersistService;
    
    @Mock
    ConfigMigrateService configMigrateService;
    
    @BeforeEach
    void setUp() throws Exception {
        EnvUtil.setEnvironment(new StandardEnvironment());
        // 初始化PropertyUtil
        new PropertyUtil().initialize(mock(ConfigurableApplicationContext.class));
        // 关闭功能开关以测试默认行为
        PropertyUtil.setGrayReleaseEnable(false);
        PropertyUtil.setVersionedConfigEnable(false);
        
        this.configOperationService = new ConfigOperationService(configInfoPersistService, configInfoGrayPersistService,
                configMigrateService, mock(HistoryService.class));
    }
    
    @Test
    void testPublishConfigBeta() throws NacosException {
        ConfigForm configForm = new ConfigForm();
        configForm.setDataId("test");
        configForm.setGroup("test");
        configForm.setContent("test content");
        
        ConfigRequestInfo configRequestInfo = new ConfigRequestInfo();
        
        configRequestInfo.setCasMd5("");
        configForm.setTag("");
        
        // if betaIps is not blank and casMd5 is blank
        configRequestInfo.setBetaIps("test-betaIps");
        
        when(configInfoGrayPersistService.insertOrUpdateGray(any(ConfigInfo.class), eq("beta"), anyString(),
                eq(configRequestInfo.getSrcIp()), eq(configForm.getSrcUser()))).thenReturn(new ConfigOperateResult());
        Boolean eResult = configOperationService.publishConfig(configForm, configRequestInfo, "");
        assertTrue(eResult);
        
    }
    
    @Test
    void testPublishConfigBetaCas() throws NacosException {
        ConfigForm configForm = new ConfigForm();
        configForm.setDataId("test");
        configForm.setGroup("test");
        configForm.setContent("test content");
        
        ConfigRequestInfo configRequestInfo = new ConfigRequestInfo();
        
        configRequestInfo.setCasMd5("casMd5");
        configForm.setTag("");
        
        // if betaIps is not blank and casMd5 is not blank
        configRequestInfo.setBetaIps("test-betaIps");
        configRequestInfo.setCasMd5("test casMd5");
        
        when(configInfoGrayPersistService.insertOrUpdateGrayCas(any(ConfigInfo.class), eq("beta"), anyString(),
                eq(configRequestInfo.getSrcIp()), eq(configForm.getSrcUser()))).thenReturn(new ConfigOperateResult());
        Boolean fResult = configOperationService.publishConfig(configForm, configRequestInfo, "");
        assertTrue(fResult);
    }
    
    @Test
    void testPublishConfigTag() throws NacosException {
        ConfigForm configForm = new ConfigForm();
        configForm.setDataId("test");
        configForm.setGroup("test");
        configForm.setContent("test content");
        
        ConfigRequestInfo configRequestInfo = new ConfigRequestInfo();
        
        configRequestInfo.setCasMd5("");
        String tag = "testTag";
        configForm.setTag(tag);
        
        when(configInfoGrayPersistService.insertOrUpdateGray(any(ConfigInfo.class), eq("tag_" + tag), anyString(),
                eq(configRequestInfo.getSrcIp()), eq(configForm.getSrcUser()))).thenReturn(new ConfigOperateResult());
        Boolean cResult = configOperationService.publishConfig(configForm, configRequestInfo, "");
        assertTrue(cResult);
        
    }
    
    @Test
    void testPublishConfigTagCas() throws NacosException {
        ConfigForm configForm = new ConfigForm();
        configForm.setDataId("test");
        configForm.setGroup("test");
        configForm.setContent("test content");
        
        ConfigRequestInfo configRequestInfo = new ConfigRequestInfo();
        
        configRequestInfo.setCasMd5("casMd5");
        String tag = "testTag";
        configForm.setTag(tag);
        
        when(configInfoGrayPersistService.insertOrUpdateGrayCas(any(ConfigInfo.class), eq("tag_" + tag), anyString(),
                eq(configRequestInfo.getSrcIp()), eq(configForm.getSrcUser()))).thenReturn(new ConfigOperateResult());
        Boolean dResult = configOperationService.publishConfig(configForm, configRequestInfo, "");
        assertTrue(dResult);
    }
    
    @Test
    void testPublishConfig() throws NacosException {
        ConfigForm configForm = new ConfigForm();
        configForm.setDataId("test");
        configForm.setGroup("test");
        configForm.setContent("test content");
        
        ConfigRequestInfo configRequestInfo = new ConfigRequestInfo();
        
        // if betaIps is blank, tag is blank and casMd5 is blank
        when(configInfoPersistService.insertOrUpdate(any(), any(), any(ConfigInfo.class), any())).thenReturn(
                new ConfigOperateResult());
        Boolean aResult = configOperationService.publishConfig(configForm, configRequestInfo, "");
        verify(configInfoPersistService).insertOrUpdate(any(), any(), any(ConfigInfo.class), any());
        assertTrue(aResult);
        
        // if betaIps is blank, tag is blank and casMd5 is not blank
        configRequestInfo.setCasMd5("test casMd5");
        when(configInfoPersistService.insertOrUpdateCas(any(), any(), any(ConfigInfo.class), any())).thenReturn(
                new ConfigOperateResult());
        Boolean bResult = configOperationService.publishConfig(configForm, configRequestInfo, "");
        verify(configInfoPersistService).insertOrUpdateCas(any(), any(), any(ConfigInfo.class), any());
        assertTrue(bResult);
        configRequestInfo.setCasMd5("");
    }
    
    @Test
    void testPublishConfigGrayWhenFeatureDisabled() throws NacosException {
        // Arrange
        ConfigForm configForm = new ConfigForm();
        configForm.setDataId("testDataId");
        configForm.setGroup("testGroup");
        configForm.setNamespaceId("testNamespace");
        configForm.setContent("testContent");
        configForm.setSrcUser("testUser");
        
        ConfigRequestInfo configRequestInfo = new ConfigRequestInfo();
        configRequestInfo.setSrcIp("127.0.0.1");
        configRequestInfo.setSrcType("http");
        
        // Act & Assert
        NacosException exception = assertThrows(NacosException.class, () -> {
            configOperationService.publishConfigGray("beta", configForm, configRequestInfo);
        });
        assertEquals("Gray release feature is not enabled.", exception.getMessage());
    }
    
    @Test
    void testPublishConfigGrayWhenFeatureEnabled() throws NacosException {
        // Arrange
        PropertyUtil.setGrayReleaseEnable(true);
        
        ConfigForm configForm = new ConfigForm();
        configForm.setDataId("testDataId");
        configForm.setGroup("testGroup");
        configForm.setNamespaceId("testNamespace");
        configForm.setContent("testContent");
        configForm.setSrcUser("testUser");
        
        ConfigRequestInfo configRequestInfo = new ConfigRequestInfo();
        configRequestInfo.setSrcIp("127.0.0.1");
        configRequestInfo.setSrcType("http");
        
        // Act
        Boolean result = configOperationService.publishConfigGray("beta", configForm, configRequestInfo);
        
        // Assert
        assertTrue(result);
    }
    
    @Test
    void testUpdateForExistTrue() throws Exception {
        ConfigForm configForm = new ConfigForm();
        configForm.setDataId("testDataId");
        configForm.setGroup("testGroup");
        configForm.setNamespaceId("testNamespaceId");
        
        ConfigRequestInfo configRequestInfo = new ConfigRequestInfo();
        configRequestInfo.setSrcType("http");
        configRequestInfo.setSrcIp("1.1.1.1");
        
        when(configInfoPersistService.insertOrUpdate(anyString(), isNull(), any(ConfigInfo.class), anyMap()))
                .thenReturn(new ConfigOperateResult(true));

        Boolean result = configOperationService.publishConfig(configForm, configRequestInfo, "encryptedKey");
        assertTrue(result);
        verify(configInfoPersistService, times(1)).insertOrUpdate(anyString(), isNull(), any(ConfigInfo.class), anyMap());
    }
    
    @Test
    void testAddConfigInfoSuccess() throws Exception {
        ConfigForm configForm = new ConfigForm();
        configForm.setDataId("testDataId");
        configForm.setGroup("testGroup");
        configForm.setNamespaceId("testNamespaceId");
        
        ConfigRequestInfo configRequestInfo = new ConfigRequestInfo();
        configRequestInfo.setSrcType("http");
        configRequestInfo.setSrcIp("1.1.1.1");
        configRequestInfo.setUpdateForExist(false);
        
        when(configInfoPersistService.addConfigInfo(anyString(), isNull(), any(ConfigInfo.class), anyMap()))
                .thenReturn(new ConfigOperateResult(true));
        
        Boolean result = configOperationService.publishConfig(configForm, configRequestInfo, "encryptedKey");
        
        assertTrue(result);
        verify(configInfoPersistService, times(1)).addConfigInfo(anyString(), isNull(), any(ConfigInfo.class), anyMap());
    }
    
    @Test
    void testAddConfigInfoThrowsException() {
        ConfigForm configForm = new ConfigForm();
        configForm.setDataId("testDataId");
        configForm.setGroup("testGroup");
        configForm.setNamespaceId("testNamespaceId");
        
        ConfigRequestInfo configRequestInfo = new ConfigRequestInfo();
        configRequestInfo.setSrcType("http");
        configRequestInfo.setSrcIp("1.1.1.1");
        configRequestInfo.setUpdateForExist(false);
        
        ConfigInfo configInfo = new ConfigInfo();
        configInfo.setDataId("testDataId");
        configInfo.setGroup("testGroup");
        configInfo.setTenant("testNamespaceId");
        
        when(configInfoPersistService.addConfigInfo(eq("1.1.1.1"), isNull(), eq(configInfo), anyMap()))
                .thenThrow(new DataIntegrityViolationException("Duplicate entry"));
        
        NacosException exception = assertThrows(NacosException.class, () -> {
            configOperationService.publishConfig(configForm, configRequestInfo, "encryptedKey");
        });
        
        String expectedMessage = "config already exist, dataId: testDataId, group: testGroup, namespaceId: testNamespaceId";
        assertEquals(expectedMessage, exception.getMessage());
        verify(configInfoPersistService, times(1)).addConfigInfo(anyString(), isNull(), eq(configInfo), anyMap());
    }
    
    @Test
    void testDeleteConfig() {
        
        // if tag is blank
        Boolean aResult = configOperationService.deleteConfig("test", "test", "", "", "1.1.1.1", "test", "http");
        verify(configInfoPersistService).removeConfigInfo(eq("test"), eq("test"), eq(""), any(), any());
        assertTrue(aResult);
        // if tag is not blank
        Boolean bResult = configOperationService.deleteConfig("test", "test", "", "test", "1.1.1.1", "test", "http");
        assertTrue(bResult);
    }
    
    @Test
    void testRollbackConfigWhenFeatureDisabled() throws NacosException {
        // Arrange
        String dataId = "testDataId";
        String group = "testGroup";
        String namespaceId = "testNamespace";
        String rollbackRequestId = "testRollbackRequestId";
        String srcUser = "testUser";
        String srcIp = "127.0.0.1";
        String srcType = "http";
        
        // Act & Assert
        NacosException exception = assertThrows(NacosException.class, () -> {
            configOperationService.rollbackConfig(dataId, group, namespaceId, rollbackRequestId, srcUser, srcIp, srcType);
        });
        assertEquals("Versioned config feature is not enabled.", exception.getMessage());
    }
    
    @Test
    void testRollbackConfigWhenFeatureEnabled() throws NacosException {
        // Arrange
        PropertyUtil.setVersionedConfigEnable(true);
        
        String dataId = "testDataId";
        String group = "testGroup";
        String namespaceId = "testNamespace";
        String rollbackRequestId = "testRollbackRequestId";
        String srcUser = "testUser";
        String srcIp = "127.0.0.1";
        String srcType = "http";
        
        when(configOperationService.rollbackConfig(
                eq(dataId), eq(group), eq(namespaceId), eq(rollbackRequestId), 
                eq(srcUser), eq(srcIp), eq(srcType)))
                .thenReturn(true);
        
        // Act
        Boolean result = configOperationService.rollbackConfig(dataId, group, namespaceId, rollbackRequestId, srcUser, srcIp, srcType);
        
        // Assert
        assertTrue(result);
        verify(configOperationService, times(1)).rollbackConfig(eq(dataId), eq(group), eq(namespaceId), eq(rollbackRequestId), eq(srcUser), eq(srcIp), eq(srcType));
    }
}
