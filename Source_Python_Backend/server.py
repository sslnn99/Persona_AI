import uvicorn
from fastapi import FastAPI, HTTPException
from fastapi.responses import StreamingResponse # ✅ 引入流式响应
from pydantic import BaseModel
from contextlib import asynccontextmanager
from openai import OpenAI
import json

# ================= 配置区域 =================

# 1. 填入你的硅基流动 API Key
API_KEY = "sk-nkqicbkozcpyiypqylsjopbsytpxqkfiaszzcqiwqdmyiyuy" 

# 2. 硅基流动地址
BASE_URL = "https://api.siliconflow.cn/v1"

# 3. 模型名称 (DeepSeek-V3)
MODEL_NAME = "deepseek-ai/DeepSeek-V3"

# ===========================================

client = OpenAI(api_key=API_KEY, base_url=BASE_URL)

@asynccontextmanager
async def lifespan(app: FastAPI):
    print("\n" + "="*50)
    print("✅ 云端 AI 服务器已启动 (流式版)")
    print(f"   模型: {MODEL_NAME}")
    print("="*50 + "\n")
    yield
    print("🛑 服务器已关闭")

app = FastAPI(lifespan=lifespan)

# --- 通用普通调用函数 (用于非流式接口：推荐、动态、进化) ---
def call_ai_model(messages, temperature=0.7):
    try:
        response = client.chat.completions.create(
            model=MODEL_NAME,
            messages=messages,
            temperature=temperature,
            stream=False
        )
        return response.choices[0].message.content.strip()
    except Exception as e:
        print(f"❌ API 调用失败: {e}")
        raise HTTPException(status_code=500, detail=f"云端API报错: {str(e)}")

# --- 通用 JSON 解析函数 ---
def parse_json_from_ai(raw_text):
    try:
        clean_text = raw_text.replace("```json", "").replace("```", "").strip()
        start = clean_text.find('{')
        end = clean_text.rfind('}')
        if start != -1 and end != -1:
            json_str = clean_text[start : end+1]
            return json.loads(json_str)
        else:
            return json.loads(clean_text)
    except json.JSONDecodeError:
        print(f"❌ JSON 解析失败，原始文本: {raw_text}")
        return None


# ================= 接口定义 =================

# --- 1. 聊天接口 (修正为纯流式) ---
class ChatRequest(BaseModel):
    message: str
    persona_prompt: str
    history: list = []

@app.post("/chat")
def chat_endpoint(req: ChatRequest):
    print(f"📱 [流式聊天] 收到: {req.message}")

    # 构建历史记录文本
    history_text = ""
    for msg in req.history:
        role = "User" if msg['role'] == "user" else "Assistant"
        history_text += f"{role}: {msg['content']}\n"

    full_prompt = f"""
        Instructions:
        1. STRICT ROLEPLAY. Character: {req.persona_prompt}
        2. Never admit being AI.
        3. Keep responses concise.
        4. Use Markdown syntax (bold, list) directly. 
        5. ⚠️ CRITICAL: DO NOT wrap the entire response in markdown code blocks (```). Do not use code blocks unless you are actually writing programming code.
        
        History:
        {history_text}
        
        User: {req.message}
        Assistant:
        """

    # ✅✅✅ 修正点：定义生成器，并只返回 StreamingResponse
    def generate_stream():
        try:
            stream = client.chat.completions.create(
                model=MODEL_NAME,
                messages=[{"role": "user", "content": full_prompt}],
                stream=True,  # 开启流式
                temperature=0.7
            )
            
            # 用于缓冲，检查是否出现 "User:"
            full_response = ""
            
            for chunk in stream:
                content = chunk.choices[0].delta.content
                if content:
                    # 简单的防自问自答逻辑：如果发现 User: 就停止
                    # 注意：流式模式下很难完美做这个，简单处理即可
                    if "User:" in content or "User：" in content:
                        break
                    
                    yield content # 实时吐出数据
                    
        except Exception as e:
            yield f"[Error: {str(e)}]"

    # 直接返回流，后面的代码不要了
    return StreamingResponse(generate_stream(), media_type="text/plain")


# --- 2. 推荐人设接口 (保持不变) ---
@app.get("/recommend_persona")
def recommend_persona_endpoint():
    print("✨ [推荐] 正在请求云端生成...")
    
    prompt = """
    请生成一个独特且有趣的角色推荐。
    输出必须是严格的 JSON 格式，包含以下键：
    - "name": 角色的名字 (必须是中文)。
    - "description": 角色的简短描述 (必须是中文),在这里描述角色的外貌！！！。
    - "prompt": 角色的核心扮演指令 (System Prompt)。
    
    示例格式：{"name": "...", "description": "...", "prompt": "..."}
    不要输出任何 Markdown 标记或额外解释。
    """
    
    raw_text = call_ai_model([{"role": "user", "content": prompt}], temperature=0.9)
    
    data = parse_json_from_ai(raw_text)
    if data:
        return data
    else:
        raise HTTPException(status_code=500, detail="生成格式错误")


# --- 3. 生成动态接口 (图文版) ---
class PostRequest(BaseModel):
    persona_prompt: str

@app.post("/generate_post")
def generate_post_endpoint(req: PostRequest):
    print(f"📸 [图文动态] 正在生成...")
    
    post_prompt = f"""
    System: {req.persona_prompt}
    Task: Create a social media post with an image idea.
    
    Instructions:
    1. Write a short post content (under 50 words).
    2. Describe an image that fits this post visually (in English, for image generation).
    3. Output STRICTLY in this JSON format:
    {{
        "post_content": "...",
        "image_prompt": "A detailed description of the visual scene in English..."
    }}
    4. Output ONLY the JSON.
    """
    
    raw_text = call_ai_model([{"role": "user", "content": post_prompt}])
    
    data = parse_json_from_ai(raw_text)
    if data:
        print(f"✅ [图文] 内容: {data.get('post_content')}")
        return data
    else:
        return {"post_content": raw_text, "image_prompt": ""}


# --- 4. 人设进化接口 ---
class EvolveRequest(BaseModel):
    old_prompt: str
    history: list = []

@app.post("/evolve_persona")
def evolve_persona_endpoint(req: EvolveRequest):
    print(f"🧬 [进化] 正在分析...")
    
    history_text = "\n".join([f"{m['role']}: {m['content']}" for m in req.history])
    
    prompt = f"""
    System: You are an expert character designer.
    Task: Update the character's System Prompt based on the recent conversation history.
    
    Old System Prompt:
    {req.old_prompt}
    
    Recent Conversation:
    {history_text}
    
    Instructions:
    1. Analyze if the character's personality or relationship with the user has changed.
    2. Rewrite the System Prompt to reflect these changes.
    3. Output STRICTLY valid JSON: {{"new_prompt": "YOUR NEW PROMPT HERE"}}
    4. DO NOT output any analysis. ONLY THE JSON.
    """
    
    raw_text = call_ai_model([{"role": "user", "content": prompt}])
    
    data = parse_json_from_ai(raw_text)
    if data:
        return data
    else:
        return {"new_prompt": req.old_prompt}



# ✅✅✅ 5. 智能推荐接口 (新增算法核心)
class RecommendRequest(BaseModel):
    liked_personas: list 
    candidate_personas: list

@app.post("/smart_recommend")
def smart_recommend_endpoint(req: RecommendRequest):
    print(f"🧠 [智能推荐] 分析用户偏好...")

    if not req.liked_personas:
        # 冷启动：如果没关注任何人，推荐前两个
        return {"recommendations": req.candidate_personas[:2], "reason": "为您推荐热门角色"}

    liked_text = "\n".join([f"- {p}" for p in req.liked_personas])
    candidate_text = "\n".join([f"- ID:{i}, Desc:{p}" for i, p in enumerate(req.candidate_personas)])

    prompt = f"""
    Task: Intelligent Recommendation System.
    
    User's Liked Characters (Interest Profile):
    {liked_text}
    
    Candidate Pool:
    {candidate_text}
    
    Instructions:
    1. Analyze the user's taste based on Liked Characters.
    2. Select the top 2 matches from the Candidate Pool.
    3. Output STRICTLY in JSON format: 
       {{"indices": [index1, index2], "reason": "One sentence explaining why these match the user's taste"
       Output the reason in Chinese!!!}}
    """

    raw_text = call_ai_model([{"role": "user", "content": prompt}], temperature=0.1)
    data = parse_json_from_ai(raw_text)
    
    recommended_list = []
    reason = "AI 为您精选"
    
    if data and "indices" in data:
        for idx in data["indices"]:
            if 0 <= idx < len(req.candidate_personas):
                recommended_list.append(req.candidate_personas[idx])
        if "reason" in data:
            reason = data["reason"]
            
    print(f"✅ [智能推荐] 完成: {reason}")
    return {"recommendations": recommended_list, "reason": reason}


if __name__ == "__main__":
    uvicorn.run(app, host="0.0.0.0", port=8000)