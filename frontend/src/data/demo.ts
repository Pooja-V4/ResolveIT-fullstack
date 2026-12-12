import type { DemoState } from "../types";

const now = new Date();
const daysAgo = (days: number, hours = 0) =>
  new Date(now.getTime() - (days * 24 + hours) * 60 * 60 * 1000).toISOString();

export const demoCredentials = [
  { email: "employee@workdesk.com", password: "Employee@123", employeeId: 1 },
  { email: "agent@workdesk.com", password: "Agent@123", employeeId: 2 },
  { email: "admin@workdesk.com", password: "Admin@123", employeeId: 3 },
];

export const initialDemoState: DemoState = {
  employees: [
    { employee_id: 1, name: "Maya Chen", email: "employee@workdesk.com", role: "EMPLOYEE", active: true, department: "Product", title: "Product Designer" },
    { employee_id: 2, name: "Ethan Cole", email: "agent@workdesk.com", role: "SUPPORT_AGENT", active: true, department: "IT Support", title: "Support Specialist" },
    { employee_id: 3, name: "Olivia Martin", email: "admin@workdesk.com", role: "ADMIN", active: true, department: "IT Operations", title: "System Administrator" },
    { employee_id: 4, name: "Noah Williams", email: "noah@workdesk.com", role: "SUPPORT_AGENT", active: true, department: "IT Support", title: "Network Specialist" },
    { employee_id: 5, name: "Sophia Patel", email: "sophia@workdesk.com", role: "EMPLOYEE", active: true, department: "Finance", title: "Financial Analyst" },
    { employee_id: 6, name: "Liam Brooks", email: "liam@workdesk.com", role: "SUPPORT_AGENT", active: false, department: "IT Support", title: "Support Technician" },
    { employee_id: 7, name: "Ava Johnson", email: "ava@workdesk.com", role: "EMPLOYEE", active: true, department: "People", title: "People Partner" },
  ],
  categories: [
    { category_id: 1, name: "HARDWARE", description: "Devices, peripherals and physical equipment" },
    { category_id: 2, name: "SOFTWARE", description: "Applications, access and software errors" },
    { category_id: 3, name: "NETWORK", description: "Connectivity, VPN and network access" },
    { category_id: 4, name: "OTHER", description: "General requests and uncategorized issues" },
  ],
  tickets: [
    { ticket_id: 1048, title: "VPN disconnects every few minutes", description: "The company VPN drops after 5–10 minutes while working from home. Reconnecting works temporarily.", employee_id: 1, assigned_to_employee_id: 4, category_id: 3, priority_id: 3, status_id: 2, created_at: daysAgo(0, 3), updated_at: daysAgo(0, 1) },
    { ticket_id: 1047, title: "External monitor not detected", description: "The second monitor is no longer detected through the USB-C dock.", employee_id: 1, assigned_to_employee_id: 2, category_id: 1, priority_id: 2, status_id: 1, created_at: daysAgo(1), updated_at: daysAgo(1) },
    { ticket_id: 1046, title: "Cannot export finance report", description: "Exporting the monthly report results in an unknown application error.", employee_id: 5, assigned_to_employee_id: 2, category_id: 2, priority_id: 3, status_id: 2, created_at: daysAgo(1, 4), updated_at: daysAgo(0, 5) },
    { ticket_id: 1045, title: "Password reset request", description: "Need help resetting credentials for the benefits portal.", employee_id: 7, assigned_to_employee_id: 2, category_id: 2, priority_id: 1, status_id: 3, created_at: daysAgo(2), updated_at: daysAgo(1) },
    { ticket_id: 1044, title: "Keyboard replacement", description: "Several keys on the office keyboard are sticking.", employee_id: 1, assigned_to_employee_id: 2, category_id: 1, priority_id: 1, status_id: 4, created_at: daysAgo(5), updated_at: daysAgo(2) },
    { ticket_id: 1043, title: "Meeting room Wi-Fi unavailable", description: "The Wi-Fi in Atlas meeting room is not visible.", employee_id: 5, assigned_to_employee_id: 4, category_id: 3, priority_id: 2, status_id: 1, created_at: daysAgo(3), updated_at: daysAgo(3) },
    { ticket_id: 1042, title: "Install design review plugin", description: "Requesting approved design review plugin installation.", employee_id: 1, assigned_to_employee_id: null, category_id: 2, priority_id: 1, status_id: 1, created_at: daysAgo(4), updated_at: daysAgo(4) },
    { ticket_id: 1041, title: "Payroll printer queue stuck", description: "Documents remain in queue and do not reach the printer.", employee_id: 5, assigned_to_employee_id: null, category_id: 1, priority_id: 3, status_id: 1, created_at: daysAgo(6), updated_at: daysAgo(6) },
    { ticket_id: 1040, title: "New starter equipment setup", description: "Prepare laptop and standard accessories for new team member.", employee_id: 7, assigned_to_employee_id: 4, category_id: 4, priority_id: 2, status_id: 3, created_at: daysAgo(8), updated_at: daysAgo(2) },
  ],
  history: [
    { history_id: 1, ticket_id: 1048, previous_status_id: null, new_status_id: 1, changed_by_employee_id: 1, changed_at: daysAgo(0, 3), remarks: "Ticket created" },
    { history_id: 2, ticket_id: 1048, previous_status_id: 1, new_status_id: 2, changed_by_employee_id: 4, changed_at: daysAgo(0, 1), remarks: "Reviewing VPN client logs and gateway connection." },
    { history_id: 3, ticket_id: 1047, previous_status_id: null, new_status_id: 1, changed_by_employee_id: 1, changed_at: daysAgo(1), remarks: "Ticket created" },
    { history_id: 4, ticket_id: 1046, previous_status_id: null, new_status_id: 1, changed_by_employee_id: 5, changed_at: daysAgo(1, 4), remarks: "Ticket created" },
    { history_id: 5, ticket_id: 1046, previous_status_id: 1, new_status_id: 2, changed_by_employee_id: 2, changed_at: daysAgo(0, 5), remarks: "Reproduced error. Checking report service permissions." },
  ],
  assignments: [
    { id: 1, ticket_id: 1048, previous_agent_id: null, new_agent_id: 4, changed_by_employee_id: 3, changed_at: daysAgo(0, 2) },
    { id: 2, ticket_id: 1047, previous_agent_id: null, new_agent_id: 2, changed_by_employee_id: 3, changed_at: daysAgo(1) },
  ],
  notifications: [
    { id: 1, employee_id: 1, title: "Ticket in progress", message: "#1048 is now being investigated by Noah.", read: false, created_at: daysAgo(0, 1) },
    { id: 2, employee_id: 2, title: "New assignment", message: "Ticket #1047 was assigned to you.", read: false, created_at: daysAgo(1) },
    { id: 3, employee_id: 3, title: "High priority unassigned", message: "Ticket #1041 is waiting for assignment.", read: false, created_at: daysAgo(6) },
    { id: 4, employee_id: 1, title: "Ticket resolved", message: "#1044 was closed after confirmation.", read: true, created_at: daysAgo(2) },
  ],
};
