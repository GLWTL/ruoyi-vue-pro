package cn.iocoder.yudao.module.ai.tool.method;

import cn.iocoder.yudao.module.system.controller.admin.dict.vo.type.DictTypeSaveReqVO;
import cn.iocoder.yudao.module.system.dal.dataobject.dict.DictTypeDO;
import cn.iocoder.yudao.module.system.service.dict.DictTypeService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.List;


@RequiredArgsConstructor
public class DictTypeTool {

    private final DictTypeService dictTypeService;

    @Tool(name = "query_dict_types", description = "查询全部字典类型")
    @PreAuthorize("@ss.hasPermission('system:dict:query')")
    public List<DictTypeDO> queryDictTypes() {
        return dictTypeService.getDictTypeList();
    }

    @Tool(name = "get_dict_type", description = "根据字典类型编码查询字典类型")
    @PreAuthorize("@ss.hasPermission('system:dict:query')")
    public DictTypeDO getDictType(
            @ToolParam(description = "字典类型编码") String type) {
        return dictTypeService.getDictType(type);
    }

    @Tool(name = "create_dict_type", description = "新增字典类型")
    @PreAuthorize("@ss.hasPermission('system:dict:create')")
    public Long createDictType(
            @ToolParam(description = "字典名称") String name,
            @ToolParam(description = "字典编码") String type,
            @ToolParam(description = "状态，0启用，1停用") Integer status,
            @ToolParam(description = "备注") String remark) {

        DictTypeSaveReqVO req = new DictTypeSaveReqVO();
        req.setName(name);
        req.setType(type);
        req.setStatus(status);
        req.setRemark(remark);
        return dictTypeService.createDictType(req);
    }

    @Tool(name = "update_dict_type", description = "修改字典类型")
    @PreAuthorize("@ss.hasPermission('system:dict:update')")
    public String updateDictType(
            @ToolParam(description = "字典类型 ID") Long id,
            @ToolParam(description = "字典名称") String name,
            @ToolParam(description = "字典编码") String type,
            @ToolParam(description = "状态，0启用，1停用") Integer status,
            @ToolParam(description = "备注") String remark) {

        DictTypeSaveReqVO req = new DictTypeSaveReqVO();
        req.setId(id);
        req.setName(name);
        req.setType(type);
        req.setStatus(status);
        req.setRemark(remark);
        dictTypeService.updateDictType(req);
        return "字典类型修改成功";
    }

    @Tool(name = "delete_dict_type", description = "删除字典类型")
    @PreAuthorize("@ss.hasPermission('system:dict:delete')")
    public String deleteDictType(
            @ToolParam(description = "字典类型 ID") Long id) {
        dictTypeService.deleteDictType(id);
        return "字典类型删除成功";
    }
}
