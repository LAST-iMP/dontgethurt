package com.lastimp.dgh.compact.organBridge;

/**
 * prepare 不修改身体；apply 只写器官数据；finish 才调用上游回调和同步。
 * 多个来源全部 apply 成功后才发放拆出物。apply 出错时，包括出错来源在内倒序回滚。
 */
public interface PreparedSurgery {
    void apply();

    void rollback();

    void finish();
}
