export interface User { id: number; email: string; username: string; role: "USER" | "ADMIN"; }
export interface RoadmapStep { id: number; title: string; description: string; completed: boolean; }
export interface DashboardStat { topic: string; totalSteps: number; completedSteps: number; percentage: number; }
