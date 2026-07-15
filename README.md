# API Monitor

A lightweight CLI tool that monitors REST APIs for changes. It crawls all reachable endpoints, stores a baseline snapshot, and alerts you when something changes.

## Features

- Automatic endpoint discovery
- Detects added/removed endpoints
- Detects field changes
- Slack notifications
- Lightweight (Java 17, no Spring)
- Fast concurrent crawling

## Quick Start

```bash
# Clone the repository
git clone https://github.com/yourusername/api-monitor.git
cd api-monitor

# Build the project
mvn clean package

# Set the API to monitor
export API_BASE_URL=https://jsonplaceholder.typicode.com

# Run the monitor
java -jar target/api-monitor-1.0.0.jar