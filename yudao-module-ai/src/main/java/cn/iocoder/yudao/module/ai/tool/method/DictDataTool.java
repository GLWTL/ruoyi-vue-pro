package cn.iocoder.yudao.module.ai.tool.method;

import cn.iocoder.yudao.module.system.controller.admin.dict.vo.data.DictDataSaveReqVO;
import cn.iocoder.yudao.module.system.dal.dataobject.dict.DictDataDO;
import cn.iocoder.yudao.module.system.service.dict.DictDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.List;


@RequiredArgsConstructor
public class DictDataTool {

    private final DictDataService dictDataService;

    @Tool(name = "query_dict_data", description = "根据字典类型查询字典数据")
    @PreAuthorize("@ss.hasPermission('system:dict:query')")
    public List<DictDataDO> queryDictData(
            @ToolParam(description = "字典类型编码，例如 sys_common_sex")
            String dictType) {
        return dictDataService.getDictDataListByDictType(dictType);
    }

    @Tool(name = "get_dict_data", description = "根据 ID 查询字典数据")
    @PreAuthorize("@ss.hasPermission('system:dict:query')")
    public DictDataDO getDictData(
            @ToolParam(description = "字典数据 ID") Long id) {
        return dictDataService.getDictData(id);
    }

    @Tool(name = "create_dict_data", description = "新增字典数据")
    @PreAuthorize("@ss.hasPermission('system:dict:create')")
    public Long createDictData(
            @ToolParam(description = "排序") Integer sort,
            @ToolParam(description = "标签") String label,
            @ToolParam(description = "值") String value,
            @ToolParam(description = "字典类型编码") String dictType,
            @ToolParam(description = "状态，0启用，1停用") Integer status,
            @ToolParam(description = "颜色类型") String colorType,
            @ToolParam(description = "CSS 类名") String cssClass,
            @ToolParam(description = "备注") String remark) {

        DictDataSaveReqVO req = new DictDataSaveReqVO();
        req.setSort(sort);
        req.setLabel(label);
        req.setValue(value);
        req.setDictType(dictType);
        req.setStatus(status);
        req.setColorType(colorType);
        req.setCssClass(cssClass);
        req.setRemark(remark);
        return dictDataService.createDictData(req);
    }

    @Tool(name = "update_dict_data", description = "修改字典数据")
    @PreAuthorize("@ss.hasPermission('system:dict:update')")
    public String updateDictData(
            @ToolParam(description = "字典数据 ID") Long id,
            @ToolParam(description = "排序") Integer sort,
            @ToolParam(description = "标签") String label,
            @ToolParam(description = "值") String value,
            @ToolParam(description = "字典类型编码") String dictType,
            @ToolParam(description = "状态，0启用，1停用") Integer status,
            @ToolParam(description = "颜色类型") String colorType,
            @ToolParam(description = "CSS 类名") String cssClass,
            @ToolParam(description = "备注") String remark) {

        DictDataSaveReqVO req = new DictDataSaveReqVO();
        req.setId(id);
        req.setSort(sort);
        req.setLabel(label);
        req.setValue(value);
        req.setDictType(dictType);
        req.setStatus(status);
        req.setColorType(colorType);
        req.setCssClass(cssClass);
        req.setRemark(remark);
        dictDataService.updateDictData(req);
        return "字典数据修改成功";
    }

    @Tool(name = "delete_dict_data", description = "删除字典数据")
    @PreAuthorize("@ss.hasPermission('system:dict:delete')")
    public String deleteDictData(
            @ToolParam(description = "字典数据 ID") Long id) {
        dictDataService.deleteDictData(id);
        return "字典数据删除成功";
    }
}
