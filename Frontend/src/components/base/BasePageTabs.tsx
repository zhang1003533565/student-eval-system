import { Tabs } from 'antd';
import type { TabsProps } from 'antd';

export type BasePageTabsProps = TabsProps;

export function BasePageTabs(props: BasePageTabsProps) {
  return <Tabs {...props} />;
}
