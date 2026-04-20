const axios = require('axios');

/**
 * 旅行规划助手 Skill
 * 用于帮助用户生成详细的旅行行程表
 */

class TravelPlannerSkill {
  constructor() {
    this.name = 'travel-planner';
    this.description = '帮助用户规划旅行，生成详细的行程表';
    this.triggers = [
      '帮我规划旅行',
      '我要去旅行',
      '生成旅行计划',
      '旅行行程表'
    ];
  }

  /**
   * 处理用户请求
   * @param {string} input 用户输入
   * @returns {Promise<string>} 处理结果
   */
  async handle(input) {
    try {
      // 解析用户输入，提取旅行需求
      const travelInfo = this.parseTravelInfo(input);
      
      // 构建请求提示词
      const prompt = this.buildPrompt(travelInfo);
      
      // 调用后端 API
      const result = await this.callBackendAPI(prompt);
      
      // 处理结果
      return this.processResult(result);
    } catch (error) {
      console.error('处理旅行规划请求时出错:', error);
      return '抱歉，处理您的旅行规划请求时出错，请稍后再试。';
    }
  }

  /**
   * 解析用户输入，提取旅行需求
   * @param {string} input 用户输入
   * @returns {object} 旅行信息
   */
  parseTravelInfo(input) {
    // 简单的解析逻辑，实际项目中可能需要更复杂的 NLP 处理
    const info = {
      origin: '北京', // 默认出发地
      destination: '济南', // 默认目的地
      days: 3, // 默认天数
      budget: 5000, // 默认预算
      departureDate: new Date().toISOString().split('T')[0] // 默认出发时间
    };

    // 提取出发地
    const originMatch = input.match(/从(.*?)出发/);
    if (originMatch) {
      info.origin = originMatch[1].trim();
    }

    // 提取目的地
    const destinationMatch = input.match(/去(.*?)的|去(.*?)$/);
    if (destinationMatch) {
      info.destination = (destinationMatch[1] || destinationMatch[2]).trim();
    }

    // 提取天数
    const daysMatch = input.match(/(\d+)天/);
    if (daysMatch) {
      info.days = parseInt(daysMatch[1]);
    }

    // 提取预算
    const budgetMatch = input.match(/预算(\d+)元/);
    if (budgetMatch) {
      info.budget = parseInt(budgetMatch[1]);
    }

    return info;
  }

  /**
   * 构建请求提示词
   * @param {object} travelInfo 旅行信息
   * @returns {string} 请求提示词
   */
  buildPrompt(travelInfo) {
    return `我从${travelInfo.origin}出发去${travelInfo.destination}，出发时间是${travelInfo.departureDate}，玩${travelInfo.days}天，预算${travelInfo.budget}元，帮我做个带预算的Excel行程表。`;
  }

  /**
   * 调用后端 API
   * @param {string} prompt 请求提示词
   * @returns {Promise<object>} API 响应
   */
  async callBackendAPI(prompt) {
    const response = await axios.post('http://localhost:8083/api/agent/execute', null, {
      params: {
        prompt: prompt
      }
    });
    return response.data;
  }

  /**
   * 处理 API 响应
   * @param {object} data API 响应数据
   * @returns {string} 处理结果
   */
  processResult(data) {
    if (data.status === 'success') {
      // 提取文件路径并创建下载链接
      const content = data.result;
      const filePathMatch = content.match(/文件保存在：(.*)/);
      
      if (filePathMatch) {
        const filePath = filePathMatch[1];
        const fileName = filePath.split('/').pop();
        const downloadUrl = `http://localhost:8080${filePath.replace('D:\\travel-planner\\travel-planner', '')}`;
        
        return `旅行计划已生成，您可以通过以下链接下载行程表：\n[${fileName}](${downloadUrl})\n\n${content}`;
      } else {
        return `旅行计划已生成：\n${content}`;
      }
    } else {
      return `生成旅行计划时出错：${data.result}`;
    }
  }
}

// 导出技能模块
module.exports = new TravelPlannerSkill();
